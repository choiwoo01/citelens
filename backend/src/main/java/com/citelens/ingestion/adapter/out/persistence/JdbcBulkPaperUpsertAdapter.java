/*
 * @citelens-id: CL-ING-AOU-001
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcBatchAdapter
 * @citelens-role: 다중 행 INSERT ... RETURNING, 단건 Advisory Lock 직렬화, 대소문자 무관 병합 멱등 Upsert 어댑터
 * @citelens-reqs: FR-102, FR-103, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-001.md
 * @citelens-depends-on: CL-ING-AOU-005, CL-ING-AOU-016, CL-ING-POU-002, CL-PPR-DOM-003, CL-PPR-DOM-011
 * @citelens-db-tables: papers, paper_external_ids, citation_edges
 */
package com.citelens.ingestion.adapter.out.persistence;

import com.citelens.ingestion.application.port.out.BulkPaperUpsertPort;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcBulkPaperUpsertAdapter implements BulkPaperUpsertPort {
    private static final int INSERT_CHUNK_SIZE = 200;
    private static final String UPDATE_PAPER_SQL = """
            UPDATE papers SET
                abstract_text = COALESCE(?, papers.abstract_text),
                published_date = COALESCE(papers.published_date, ?), published_year = COALESCE(papers.published_year, ?),
                arxiv_version = NULLIF(GREATEST(COALESCE(papers.arxiv_version, 0), COALESCE(?, 0)), 0),
                venue_raw = CASE WHEN papers.venue_tier = 'PREPRINT_ONLY' AND ? <> 'PREPRINT_ONLY' THEN ? ELSE papers.venue_raw END,
                venue_tier = CASE WHEN papers.venue_tier = 'PREPRINT_ONLY' THEN ? ELSE papers.venue_tier END,
                has_code = papers.has_code OR ?, primary_repo_url = COALESCE(papers.primary_repo_url, ?),
                citation_count = GREATEST(papers.citation_count, ?), influential_citation_count = GREATEST(papers.influential_citation_count, ?),
                citation_acceleration = ?, domain_profile = ?, document_type = ?,
                review_status = CASE WHEN ? IN ('RETRACTED','CONCERN_FLAGGED') THEN ? WHEN papers.review_status = 'PREPRINT' THEN ? ELSE papers.review_status END,
                retraction_reason = COALESCE(?, papers.retraction_reason), retraction_notice_doi = COALESCE(?, papers.retraction_notice_doi),
                fwci = COALESCE(?, papers.fwci), cited_by_percentile = COALESCE(?, papers.cited_by_percentile),
                trust_signals = CAST(? AS jsonb), updated_at = NOW()
            WHERE id = ?
            """;
    private static final String UPSERT_ALIAS_SQL =
            "INSERT INTO paper_external_ids (paper_id, id_type, external_id) VALUES (?, ?, ?) ON CONFLICT (id_type, external_id) DO NOTHING";
    private static final String UPSERT_EDGE_SQL =
            "INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score) "
                    + "VALUES (?, ?, FALSE, 'UNKNOWN', 0.3) ON CONFLICT (citing_paper_id, cited_paper_id) DO UPDATE "
                    + "SET base_edge_score = GREATEST(citation_edges.base_edge_score, EXCLUDED.base_edge_score)";

    private final JdbcTemplate jdbcTemplate;
    private final PaperSqlBatchBinder batchBinder;
    private final PaperAuthorBatchUpsertHelper authorUpsertHelper;

    public JdbcBulkPaperUpsertAdapter(
            JdbcTemplate jdbcTemplate, PaperSqlBatchBinder batchBinder, PaperAuthorBatchUpsertHelper authorUpsertHelper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.batchBinder = batchBinder;
        this.authorUpsertHelper = authorUpsertHelper;
    }

    @Override
    @Transactional
    public UpsertResult upsertBatch(List<NormalizedPaperDraft> drafts) {
        if (drafts == null || drafts.isEmpty()) {
            return new UpsertResult(0, 0, 0);
        }
        if (drafts.size() == 1) {
            acquireSingleDraftLocks(drafts.get(0));
        }
        Map<String, Long> aliasMap = loadExistingAliases(drafts);
        List<NormalizedPaperDraft> toInsert = new ArrayList<>();
        List<UpdateRow> toUpdate = new ArrayList<>();
        List<AliasRow> aliasRows = new ArrayList<>();
        List<PaperAuthorBatchUpsertHelper.PaperDraftLink> authorLinks = new ArrayList<>();
        Map<String, Long> openAlexMap = new HashMap<>();

        for (NormalizedPaperDraft draft : drafts) {
            Long existingId = resolveExistingId(draft, aliasMap);
            if (existingId == null) {
                toInsert.add(draft);
            } else {
                toUpdate.add(new UpdateRow(existingId, draft));
                authorLinks.add(new PaperAuthorBatchUpsertHelper.PaperDraftLink(existingId, draft));
                registerAliases(existingId, draft, aliasMap, aliasRows, openAlexMap);
            }
        }
        bulkInsertNewPapers(toInsert, aliasMap, aliasRows, authorLinks, openAlexMap);
        if (!toUpdate.isEmpty()) {
            toUpdate.sort(Comparator.comparingLong(UpdateRow::paperId));
            jdbcTemplate.batchUpdate(UPDATE_PAPER_SQL, toUpdate, INSERT_CHUNK_SIZE,
                    (ps, row) -> batchBinder.bindUpdateRow(ps, row.paperId(), row.draft()));
        }
        aliasRows.sort(Comparator.comparing(AliasRow::idType).thenComparing(AliasRow::externalId));
        if (!aliasRows.isEmpty()) {
            jdbcTemplate.batchUpdate(UPSERT_ALIAS_SQL, aliasRows, 500, (ps, r) -> {
                ps.setLong(1, r.paperId());
                ps.setString(2, r.idType());
                ps.setString(3, r.externalId());
            });
        }
        authorUpsertHelper.upsertAuthors(authorLinks);
        hydrateOpenAlexLookup(drafts, openAlexMap);
        return new UpsertResult(drafts.size(), batchUpsertEdges(drafts, openAlexMap), toInsert.size());
    }

    private void acquireSingleDraftLocks(NormalizedPaperDraft draft) {
        List<String> lockKeys = draft.externalIds().entrySet().stream()
                .map(e -> e.getKey().name() + ":" + e.getValue().trim().toLowerCase(Locale.ROOT)).sorted().toList();
        for (String key : lockKeys) {
            jdbcTemplate.queryForObject("SELECT pg_advisory_xact_lock(hashtext(?))", Object.class, key);
        }
    }

    private void bulkInsertNewPapers(
            List<NormalizedPaperDraft> toInsert, Map<String, Long> aliasMap, List<AliasRow> aliasRows,
            List<PaperAuthorBatchUpsertHelper.PaperDraftLink> authorLinks, Map<String, Long> openAlexMap
    ) {
        for (List<NormalizedPaperDraft> chunk : batchBinder.partition(toInsert, INSERT_CHUNK_SIZE)) {
            String sql = batchBinder.buildMultiRowInsertSql(chunk.size());
            List<Long> ids = jdbcTemplate.query(con -> {
                PreparedStatement ps = con.prepareStatement(sql);
                int idx = 1;
                for (NormalizedPaperDraft draft : chunk) {
                    idx = batchBinder.bindInsertRow(con, ps, idx, draft);
                }
                return ps;
            }, (rs, rn) -> rs.getLong(1));
            for (int i = 0; i < chunk.size(); i++) {
                registerAliases(ids.get(i), chunk.get(i), aliasMap, aliasRows, openAlexMap);
                authorLinks.add(new PaperAuthorBatchUpsertHelper.PaperDraftLink(ids.get(i), chunk.get(i)));
            }
        }
    }

    private void registerAliases(
            long paperId, NormalizedPaperDraft draft, Map<String, Long> aliasMap,
            List<AliasRow> aliasRows, Map<String, Long> openAlexMap
    ) {
        for (Map.Entry<ExternalIdType, String> e : draft.externalIds().entrySet()) {
            aliasMap.put(aliasKey(e.getKey(), e.getValue()), paperId);
            aliasRows.add(new AliasRow(paperId, e.getKey().name(), e.getValue()));
            if (e.getKey() == ExternalIdType.OPENALEX) {
                openAlexMap.put(e.getValue(), paperId);
            }
        }
    }

    private Long resolveExistingId(NormalizedPaperDraft draft, Map<String, Long> aliasMap) {
        for (Map.Entry<ExternalIdType, String> e : draft.externalIds().entrySet()) {
            Long found = aliasMap.get(aliasKey(e.getKey(), e.getValue()));
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private String aliasKey(ExternalIdType type, String value) {
        return type.name() + ":" + (type == ExternalIdType.DOI ? value.toLowerCase(Locale.ROOT) : value);
    }

    private Map<String, Long> loadExistingAliases(List<NormalizedPaperDraft> drafts) {
        List<String> lowerValues = drafts.stream().flatMap(d -> d.externalIds().values().stream())
                .map(v -> v.toLowerCase(Locale.ROOT)).distinct().toList();
        List<String> exactValues = drafts.stream().flatMap(d -> d.externalIds().values().stream()).distinct().toList();
        Map<String, Long> map = new HashMap<>();
        if (exactValues.isEmpty()) {
            return map;
        }
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement("""
                    SELECT e.id_type, e.external_id, COALESCE(p.merged_into_id, p.id) AS canonical_id
                    FROM paper_external_ids e JOIN papers p ON p.id = e.paper_id
                    WHERE (e.id_type = 'DOI' AND lower(e.external_id) = ANY(?))
                       OR (e.id_type <> 'DOI' AND e.external_id = ANY(?))
                    """);
            ps.setArray(1, con.createArrayOf("varchar", lowerValues.toArray(String[]::new)));
            ps.setArray(2, con.createArrayOf("varchar", exactValues.toArray(String[]::new)));
            return ps;
        }, rs -> {
            map.put(aliasKey(ExternalIdType.valueOf(rs.getString(1)), rs.getString(2)), rs.getLong(3));
        });
        return map;
    }

    private void hydrateOpenAlexLookup(List<NormalizedPaperDraft> drafts, Map<String, Long> map) {
        List<String> refIds = drafts.stream().flatMap(d -> d.referencedOpenAlexIds().stream())
                .filter(id -> !map.containsKey(id)).distinct().toList();
        if (refIds.isEmpty()) {
            return;
        }
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "SELECT e.external_id, COALESCE(p.merged_into_id, p.id) FROM paper_external_ids e "
                            + "JOIN papers p ON p.id = e.paper_id WHERE e.id_type = 'OPENALEX' AND e.external_id = ANY(?)");
            ps.setArray(1, con.createArrayOf("varchar", refIds.toArray(String[]::new)));
            return ps;
        }, rs -> {
            map.put(rs.getString(1), rs.getLong(2));
        });
    }

    private int batchUpsertEdges(List<NormalizedPaperDraft> drafts, Map<String, Long> openAlexMap) {
        List<long[]> edges = new ArrayList<>();
        for (NormalizedPaperDraft d : drafts) {
            String citingKey = d.externalIds().get(ExternalIdType.OPENALEX);
            Long citingId = citingKey != null ? openAlexMap.get(citingKey) : null;
            if (citingId == null) {
                continue;
            }
            for (String ref : d.referencedOpenAlexIds()) {
                Long citedId = openAlexMap.get(ref);
                if (citedId != null && !citedId.equals(citingId)) {
                    edges.add(new long[]{citingId, citedId});
                }
            }
        }
        if (edges.isEmpty()) {
            return 0;
        }
        edges.sort(Comparator.comparingLong((long[] e) -> e[0]).thenComparingLong(e -> e[1]));
        jdbcTemplate.batchUpdate(UPSERT_EDGE_SQL, edges, 500, (ps, e) -> {
            ps.setLong(1, e[0]);
            ps.setLong(2, e[1]);
        });
        return edges.size();
    }

    private record AliasRow(long paperId, String idType, String externalId) {}

    private record UpdateRow(long paperId, NormalizedPaperDraft draft) {}
}
