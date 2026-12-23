/*
 * @citelens-id: CL-ING-AOU-001
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcBatchAdapter
 * @citelens-role: JDBC Batch 및 ON CONFLICT 기반 논문·별칭·인용 간선 멱등 대량 Upsert 어댑터
 * @citelens-reqs: FR-102, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-001.md
 * @citelens-depends-on: CL-ING-POU-002, CL-PPR-DOM-003, CL-PPR-DOM-011
 * @citelens-db-tables: papers, paper_external_ids, citation_edges
 */
package com.citelens.ingestion.adapter.out.persistence;

import com.citelens.ingestion.application.port.out.BulkPaperUpsertPort;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcBulkPaperUpsertAdapter implements BulkPaperUpsertPort {
    private static final String INSERT_PAPER_SQL = """
            INSERT INTO papers (
                title, abstract_text, published_date, published_year, arxiv_version,
                venue_raw, venue_tier, categories, has_code, primary_repo_url,
                is_open_access, oa_pdf_url, oa_license, citation_count,
                influential_citation_count, citation_acceleration
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
            """;

    private static final String UPDATE_PAPER_SQL = """
            UPDATE papers SET
                abstract_text = COALESCE(?, papers.abstract_text),
                published_date = COALESCE(papers.published_date, ?),
                published_year = COALESCE(papers.published_year, ?),
                arxiv_version = NULLIF(GREATEST(COALESCE(papers.arxiv_version, 0), COALESCE(?, 0)), 0),
                venue_raw = CASE WHEN papers.venue_tier = 'PREPRINT_ONLY' AND ? <> 'PREPRINT_ONLY' THEN ? ELSE papers.venue_raw END,
                venue_tier = CASE WHEN papers.venue_tier = 'PREPRINT_ONLY' THEN ? ELSE papers.venue_tier END,
                has_code = papers.has_code OR ?,
                primary_repo_url = COALESCE(papers.primary_repo_url, ?),
                citation_count = GREATEST(papers.citation_count, ?),
                influential_citation_count = GREATEST(papers.influential_citation_count, ?),
                citation_acceleration = ?,
                updated_at = NOW()
            WHERE id = ?
            """;

    private static final String UPSERT_ALIAS_SQL =
            "INSERT INTO paper_external_ids (paper_id, id_type, external_id) VALUES (?, ?, ?) "
                    + "ON CONFLICT (id_type, external_id) DO NOTHING";

    private static final String UPSERT_EDGE_SQL =
            "INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score) "
                    + "VALUES (?, ?, FALSE, 'UNKNOWN', 0.3) "
                    + "ON CONFLICT (citing_paper_id, cited_paper_id) DO UPDATE "
                    + "SET base_edge_score = GREATEST(citation_edges.base_edge_score, EXCLUDED.base_edge_score)";

    private final JdbcTemplate jdbcTemplate;

    public JdbcBulkPaperUpsertAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public UpsertResult upsertBatch(List<NormalizedPaperDraft> drafts) {
        if (drafts == null || drafts.isEmpty()) {
            return new UpsertResult(0, 0);
        }
        Map<String, Long> aliasMap = loadExistingAliases(drafts);
        List<AliasRow> aliasRows = new ArrayList<>();
        List<UpdateRow> updateRows = new ArrayList<>();
        Map<String, Long> openAlexMap = new HashMap<>();

        for (NormalizedPaperDraft draft : drafts) {
            Long paperId = resolveExistingId(draft, aliasMap);
            if (paperId == null) {
                paperId = insertPaper(draft);
            } else {
                updateRows.add(new UpdateRow(paperId, draft));
            }
            registerAliases(paperId, draft, aliasMap, aliasRows, openAlexMap);
        }

        if (!updateRows.isEmpty()) {
            jdbcTemplate.batchUpdate(UPDATE_PAPER_SQL, updateRows, 200, this::bindUpdateRow);
        }
        if (!aliasRows.isEmpty()) {
            jdbcTemplate.batchUpdate(UPSERT_ALIAS_SQL, aliasRows, 500, (ps, r) -> {
                ps.setLong(1, r.paperId());
                ps.setString(2, r.idType());
                ps.setString(3, r.externalId());
            });
        }
        hydrateOpenAlexLookup(drafts, openAlexMap);
        int edges = batchUpsertEdges(drafts, openAlexMap);
        return new UpsertResult(drafts.size(), edges);
    }

    private void registerAliases(
            long paperId, NormalizedPaperDraft draft, Map<String, Long> aliasMap,
            List<AliasRow> aliasRows, Map<String, Long> openAlexMap
    ) {
        for (Map.Entry<ExternalIdType, String> e : draft.externalIds().entrySet()) {
            aliasMap.put(e.getKey().name() + ":" + e.getValue(), paperId);
            aliasRows.add(new AliasRow(paperId, e.getKey().name(), e.getValue()));
            if (e.getKey() == ExternalIdType.OPENALEX) {
                openAlexMap.put(e.getValue(), paperId);
            }
        }
    }

    private Long resolveExistingId(NormalizedPaperDraft draft, Map<String, Long> aliasMap) {
        for (Map.Entry<ExternalIdType, String> e : draft.externalIds().entrySet()) {
            Long found = aliasMap.get(e.getKey().name() + ":" + e.getValue());
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private Map<String, Long> loadExistingAliases(List<NormalizedPaperDraft> drafts) {
        List<String> values = drafts.stream().flatMap(d -> d.externalIds().values().stream()).distinct().toList();
        Map<String, Long> map = new HashMap<>();
        if (values.isEmpty()) {
            return map;
        }
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "SELECT id_type, external_id, paper_id FROM paper_external_ids WHERE external_id = ANY(?)");
            ps.setArray(1, con.createArrayOf("varchar", values.toArray(String[]::new)));
            return ps;
        }, rs -> {
            map.put(rs.getString(1) + ":" + rs.getString(2), rs.getLong(3));
        });
        return map;
    }

    private Long insertPaper(NormalizedPaperDraft d) {
        List<Long> ids = jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(INSERT_PAPER_SQL);
            ps.setString(1, d.title());
            ps.setString(2, d.abstractText());
            ps.setDate(3, d.publishedDate() != null ? Date.valueOf(d.publishedDate()) : null);
            setNullableShort(ps, 4, d.publishedYear());
            setNullableShort(ps, 5, d.arxivVersion());
            ps.setString(6, d.venueRaw());
            ps.setString(7, d.venueTier().name());
            ps.setArray(8, con.createArrayOf("text", d.categories().toArray(String[]::new)));
            ps.setBoolean(9, d.hasCode());
            ps.setString(10, d.primaryRepoUrl());
            ps.setBoolean(11, d.isOpenAccess());
            ps.setString(12, d.oaPdfUrl());
            ps.setString(13, d.oaLicense());
            ps.setInt(14, d.citationCount());
            ps.setInt(15, d.influentialCitationCount());
            ps.setBigDecimal(16, d.citationAcceleration());
            return ps;
        }, (rs, rn) -> rs.getLong(1));
        return ids.get(0);
    }

    private void bindUpdateRow(PreparedStatement ps, UpdateRow row) throws SQLException {
        NormalizedPaperDraft d = row.draft();
        ps.setString(1, d.abstractText());
        ps.setDate(2, d.publishedDate() != null ? Date.valueOf(d.publishedDate()) : null);
        setNullableShort(ps, 3, d.publishedYear());
        setNullableShort(ps, 4, d.arxivVersion());
        ps.setString(5, d.venueTier().name());
        ps.setString(6, d.venueRaw());
        ps.setString(7, d.venueTier().name());
        ps.setBoolean(8, d.hasCode());
        ps.setString(9, d.primaryRepoUrl());
        ps.setInt(10, d.citationCount());
        ps.setInt(11, d.influentialCitationCount());
        ps.setBigDecimal(12, d.citationAcceleration());
        ps.setLong(13, row.paperId());
    }

    private void hydrateOpenAlexLookup(List<NormalizedPaperDraft> drafts, Map<String, Long> map) {
        List<String> refIds = drafts.stream().flatMap(d -> d.referencedOpenAlexIds().stream())
                .filter(id -> !map.containsKey(id)).distinct().toList();
        if (refIds.isEmpty()) {
            return;
        }
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "SELECT external_id, paper_id FROM paper_external_ids WHERE id_type = 'OPENALEX' AND external_id = ANY(?)");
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
        jdbcTemplate.batchUpdate(UPSERT_EDGE_SQL, edges, 500, (ps, e) -> {
            ps.setLong(1, e[0]);
            ps.setLong(2, e[1]);
        });
        return edges.size();
    }

    private void setNullableShort(PreparedStatement ps, int idx, Integer val) throws SQLException {
        if (val != null) {
            ps.setShort(idx, val.shortValue());
        } else {
            ps.setNull(idx, Types.SMALLINT);
        }
    }

    private record AliasRow(long paperId, String idType, String externalId) {}

    private record UpdateRow(long paperId, NormalizedPaperDraft draft) {}
}
