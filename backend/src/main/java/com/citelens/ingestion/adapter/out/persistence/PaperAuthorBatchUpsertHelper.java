/*
 * @citelens-id: CL-ING-AOU-016
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcBatchHelper
 * @citelens-role: authors·paper_authors 정렬 배치 Upsert(데드락 방지·ORCID 병합·구 링크 정리) 헬퍼
 * @citelens-reqs: FR-103, FR-404
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-016.md
 * @citelens-depends-on: CL-PPR-DOM-011, CL-PPR-DOM-021
 * @citelens-db-tables: authors, paper_authors
 */
package com.citelens.ingestion.adapter.out.persistence;

import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperAuthorDraft;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaperAuthorBatchUpsertHelper {
    private static final String UPSERT_AUTHOR_SQL = """
            INSERT INTO authors (openalex_author_id, display_name, orcid)
            VALUES (?, ?, ?)
            ON CONFLICT (openalex_author_id) DO UPDATE SET
                display_name = EXCLUDED.display_name,
                orcid = COALESCE(EXCLUDED.orcid, authors.orcid),
                updated_at = NOW()
            """;

    private static final String UPSERT_PAPER_AUTHOR_SQL = """
            INSERT INTO paper_authors (paper_id, author_id, author_position, is_corresponding)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (paper_id, author_id) DO UPDATE SET
                author_position = EXCLUDED.author_position,
                is_corresponding = EXCLUDED.is_corresponding
            """;

    private final JdbcTemplate jdbcTemplate;

    public PaperAuthorBatchUpsertHelper(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void upsertAuthors(List<PaperDraftLink> links) {
        if (links == null || links.isEmpty()) {
            return;
        }
        // TreeMap orders authors by openalex_author_id to prevent row-lock deadlocks across batches.
        Map<String, PaperAuthorDraft> uniqueAuthors = new TreeMap<>();
        for (PaperDraftLink link : links) {
            for (PaperAuthorDraft a : link.draft().authors()) {
                uniqueAuthors.merge(a.openAlexAuthorId(), a, (prev, next) ->
                        prev.orcid() != null ? prev : (next.orcid() != null ? next : prev));
            }
        }
        if (uniqueAuthors.isEmpty()) {
            return;
        }
        List<PaperAuthorDraft> authorRows = new ArrayList<>(uniqueAuthors.values());
        jdbcTemplate.batchUpdate(UPSERT_AUTHOR_SQL, authorRows, 200, (ps, a) -> {
            ps.setString(1, a.openAlexAuthorId());
            ps.setString(2, a.displayName());
            ps.setString(3, a.orcid());
        });

        Map<String, Long> authorIdMap = loadAuthorIds(new ArrayList<>(uniqueAuthors.keySet()));
        List<PaperAuthorRow> joinRows = new ArrayList<>();
        Map<Long, List<Long>> activeAuthorsByPaper = new HashMap<>();
        for (PaperDraftLink link : links) {
            if (link.draft().authors().isEmpty()) {
                continue;
            }
            List<Long> kept = new ArrayList<>();
            for (PaperAuthorDraft author : link.draft().authors()) {
                Long authorId = authorIdMap.get(author.openAlexAuthorId());
                if (authorId != null) {
                    joinRows.add(new PaperAuthorRow(
                            link.paperId(), authorId, author.position(), author.corresponding()
                    ));
                    kept.add(authorId);
                }
            }
            if (!kept.isEmpty()) {
                activeAuthorsByPaper.put(link.paperId(), kept);
            }
        }
        joinRows.sort(Comparator.comparingLong(PaperAuthorRow::paperId)
                .thenComparingLong(PaperAuthorRow::authorId));
        if (!joinRows.isEmpty()) {
            jdbcTemplate.batchUpdate(UPSERT_PAPER_AUTHOR_SQL, joinRows, 500, (ps, r) -> {
                ps.setLong(1, r.paperId());
                ps.setLong(2, r.authorId());
                ps.setShort(3, (short) Math.min(r.position(), Short.MAX_VALUE));
                ps.setBoolean(4, r.corresponding());
            });
        }
        removeStaleLinks(activeAuthorsByPaper);
    }

    private void removeStaleLinks(Map<Long, List<Long>> activeAuthorsByPaper) {
        for (Map.Entry<Long, List<Long>> e : activeAuthorsByPaper.entrySet()) {
            Long[] keptIds = e.getValue().toArray(Long[]::new);
            jdbcTemplate.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM paper_authors WHERE paper_id = ? AND NOT (author_id = ANY(?))");
                ps.setLong(1, e.getKey());
                ps.setArray(2, con.createArrayOf("bigint", keptIds));
                return ps;
            });
        }
    }

    private Map<String, Long> loadAuthorIds(List<String> openAlexAuthorIds) {
        Map<String, Long> map = new HashMap<>();
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "SELECT openalex_author_id, id FROM authors WHERE openalex_author_id = ANY(?)");
            ps.setArray(1, con.createArrayOf("varchar", openAlexAuthorIds.toArray(String[]::new)));
            return ps;
        }, rs -> {
            map.put(rs.getString(1), rs.getLong(2));
        });
        return map;
    }

    public record PaperDraftLink(long paperId, NormalizedPaperDraft draft) {}

    private record PaperAuthorRow(long paperId, long authorId, int position, boolean corresponding) {}
}
