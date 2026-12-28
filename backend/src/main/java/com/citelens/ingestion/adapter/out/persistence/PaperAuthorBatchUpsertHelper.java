/*
 * @citelens-id: CL-ING-AOU-016
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcBatchHelper
 * @citelens-role: authors 및 paper_authors 배치 Upsert 영속 헬퍼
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        Map<String, PaperAuthorDraft> uniqueAuthors = new LinkedHashMap<>();
        for (PaperDraftLink link : links) {
            for (PaperAuthorDraft author : link.draft().authors()) {
                uniqueAuthors.putIfAbsent(author.openAlexAuthorId(), author);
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
        for (PaperDraftLink link : links) {
            for (PaperAuthorDraft author : link.draft().authors()) {
                Long authorId = authorIdMap.get(author.openAlexAuthorId());
                if (authorId != null) {
                    joinRows.add(new PaperAuthorRow(
                            link.paperId(), authorId, author.position(), author.corresponding()
                    ));
                }
            }
        }
        if (!joinRows.isEmpty()) {
            jdbcTemplate.batchUpdate(UPSERT_PAPER_AUTHOR_SQL, joinRows, 500, (ps, r) -> {
                ps.setLong(1, r.paperId());
                ps.setLong(2, r.authorId());
                ps.setShort(3, (short) Math.min(r.position(), Short.MAX_VALUE));
                ps.setBoolean(4, r.corresponding());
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
