/*
 * @citelens-id: CL-LNS-AOU-007
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRepositoryAdapter
 * @citelens-role: 저자 목록(EXISTS 최적화)·동료심사 대표 분석 논문(id DESC)·author_trajectories 영속 어댑터
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-007.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-003, CL-LNS-DOM-004, CL-LNS-DOM-011, CL-LNS-POU-007, CL-SHR-DOM-001
 * @citelens-db-tables: papers, authors, paper_authors, paper_lenses, author_trajectories
 */
package com.citelens.lens.adapter.out.persistence;

import com.citelens.lens.application.port.out.AuthorTrajectoryRepositoryPort;
import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperLens;
import com.citelens.lens.domain.PromptVersion;
import com.citelens.shared.domain.PaperId;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcAuthorTrajectoryAdapter implements AuthorTrajectoryRepositoryPort {
    private static final Logger log = LoggerFactory.getLogger(JdbcAuthorTrajectoryAdapter.class);
    private static final TypeReference<Map<String, PaperLens.AxisContent>> AXES_TYPE = new TypeReference<>() {};
    private static final TypeReference<StoredPayload> PAYLOAD_TYPE = new TypeReference<>() {};
    private static final String PEER_FILTER = "p.merged_into_id IS NULL AND p.review_status IN ('VERIFIED_HIGH','PEER_REVIEWED','CONCERN_FLAGGED')";

    private final JdbcClient jdbcClient;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcAuthorTrajectoryAdapter(JdbcClient jdbcClient, JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcClient = jdbcClient;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean paperExists(PaperId paperId) {
        Integer count = jdbcClient.sql("SELECT COUNT(*) FROM papers WHERE id = :paperId AND merged_into_id IS NULL")
                .param("paperId", paperId.value()).query(Integer.class).single();
        return count != null && count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuthorTrajectory.PaperAuthorItem> findAuthorsForPaper(PaperId paperId) {
        String sql = "SELECT a.openalex_author_id, a.display_name, a.orcid, pa.author_position, pa.is_corresponding, "
                + "COUNT(DISTINCT CASE WHEN " + PEER_FILTER + " THEN p.id END) AS peer_count, "
                + "COUNT(DISTINCT CASE WHEN " + PEER_FILTER + " AND EXISTS (SELECT 1 FROM paper_lenses l WHERE l.paper_id = p.id) THEN p.id END) AS analyzed_count "
                + "FROM papers p_root JOIN paper_authors pa ON pa.paper_id = p_root.id "
                + "JOIN authors a ON a.id = pa.author_id "
                + "LEFT JOIN paper_authors pa2 ON pa2.author_id = a.id "
                + "LEFT JOIN papers p ON p.id = pa2.paper_id "
                + "WHERE p_root.id = :paperId AND p_root.merged_into_id IS NULL "
                + "GROUP BY a.id, a.openalex_author_id, a.display_name, a.orcid, pa.author_position, pa.is_corresponding "
                + "ORDER BY pa.author_position ASC";
        return jdbcClient.sql(sql).param("paperId", paperId.value())
                .query((rs, rn) -> new AuthorTrajectory.PaperAuthorItem(
                        rs.getString("openalex_author_id"), rs.getString("display_name"),
                        rs.getString("orcid"), rs.getInt("author_position"), rs.getBoolean("is_corresponding"),
                        rs.getInt("peer_count"), rs.getInt("analyzed_count")
                )).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AuthorTrajectory.AuthorProfile> findAuthorProfile(String openAlexAuthorId) {
        String sql = "SELECT a.openalex_author_id, a.display_name, a.orcid, "
                + "COUNT(DISTINCT CASE WHEN " + PEER_FILTER + " THEN p.id END) AS peer_count, "
                + "COUNT(DISTINCT CASE WHEN " + PEER_FILTER + " AND EXISTS (SELECT 1 FROM paper_lenses l WHERE l.paper_id = p.id) THEN p.id END) AS analyzed_count "
                + "FROM authors a LEFT JOIN paper_authors pa ON pa.author_id = a.id "
                + "LEFT JOIN papers p ON p.id = pa.paper_id "
                + "WHERE a.openalex_author_id = :authorId "
                + "GROUP BY a.id, a.openalex_author_id, a.display_name, a.orcid";
        return jdbcClient.sql(sql).param("authorId", openAlexAuthorId)
                .query((rs, rn) -> new AuthorTrajectory.AuthorProfile(
                        rs.getString("openalex_author_id"), rs.getString("display_name"),
                        rs.getString("orcid"), rs.getInt("peer_count"), rs.getInt("analyzed_count")
                )).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalyzedAuthorPaper> findRepresentativeAnalyzedPapers(String openAlexAuthorId, int limit) {
        String sql = "SELECT p.id, p.title, p.published_year, p.venue_raw, p.citation_count, "
                + "l.source_mode, l.schema_version, l.prompt_version, l.model_name, "
                + "l.axes_payload::text AS axes_json, l.prompt_tokens, l.completion_tokens, l.created_at AS lens_created_at "
                + "FROM authors a JOIN paper_authors pa ON pa.author_id = a.id JOIN papers p ON p.id = pa.paper_id "
                + "JOIN LATERAL (SELECT source_mode, schema_version, prompt_version, model_name, axes_payload, "
                + "prompt_tokens, completion_tokens, created_at FROM paper_lenses WHERE paper_id = p.id "
                + "ORDER BY CASE WHEN source_mode = 'FULL_TEXT_VERIFIED' THEN 0 ELSE 1 END, created_at DESC, id DESC LIMIT 1) l ON TRUE "
                + "WHERE a.openalex_author_id = :authorId AND " + PEER_FILTER
                + " ORDER BY p.published_year ASC NULLS LAST, p.citation_count DESC, p.id ASC LIMIT :limit";
        return jdbcClient.sql(sql).param("authorId", openAlexAuthorId).param("limit", limit)
                .query(this::mapAnalyzedPaper).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoredTrajectory> findStoredTrajectory(String openAlexAuthorId, String promptVersionOrNull) {
        boolean hasPv = promptVersionOrNull != null && !promptVersionOrNull.isBlank();
        String sql = "SELECT openalex_author_id, prompt_version, schema_version, source_fingerprint, "
                + "model_name, trajectory_json::text AS payload, prompt_tokens, completion_tokens, created_at "
                + "FROM author_trajectories WHERE openalex_author_id = :authorId"
                + (hasPv ? " AND prompt_version = :pv" : "") + " ORDER BY created_at DESC, id DESC LIMIT 1";
        JdbcClient.StatementSpec spec = jdbcClient.sql(sql).param("authorId", openAlexAuthorId);
        if (hasPv) {
            spec = spec.param("pv", promptVersionOrNull.trim());
        }
        return spec.query(this::mapStoredTrajectory).optional();
    }

    @Override
    @Transactional
    public void saveTrajectory(AuthorTrajectory.TrajectoryView view) {
        String payload = writeJson(new StoredPayload(
                view.overallEvolution(), view.papers(), view.shifts(), view.omittedShiftCount()
        ));
        Long[] paperIds = view.papers().stream().map(AuthorTrajectory.RepresentativePaper::paperId).toArray(Long[]::new);
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                    INSERT INTO author_trajectories (
                        openalex_author_id, prompt_version, schema_version, source_fingerprint,
                        paper_ids, trajectory_json, model_name, prompt_tokens, completion_tokens, created_at
                    ) VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?)
                    ON CONFLICT (openalex_author_id, schema_version, prompt_version)
                    DO UPDATE SET source_fingerprint = EXCLUDED.source_fingerprint, paper_ids = EXCLUDED.paper_ids,
                                  trajectory_json = EXCLUDED.trajectory_json, model_name = EXCLUDED.model_name,
                                  prompt_tokens = EXCLUDED.prompt_tokens, completion_tokens = EXCLUDED.completion_tokens,
                                  created_at = EXCLUDED.created_at
                    """);
            ps.setString(1, view.author().openAlexAuthorId());
            ps.setString(2, view.promptVersion());
            ps.setShort(3, (short) view.schemaVersion());
            ps.setString(4, view.sourceFingerprint());
            ps.setArray(5, con.createArrayOf("bigint", paperIds));
            ps.setString(6, payload);
            ps.setString(7, view.modelName());
            ps.setInt(8, Math.max(0, view.promptTokens()));
            ps.setInt(9, Math.max(0, view.completionTokens()));
            ps.setTimestamp(10, Timestamp.from(view.createdAt()));
            return ps;
        });
    }

    private AnalyzedAuthorPaper mapAnalyzedPaper(ResultSet rs, int rowNum) throws SQLException {
        long paperId = rs.getLong("id");
        int yr = rs.getInt("published_year");
        Integer year = rs.wasNull() ? null : yr;
        var lensCreatedAt = rs.getTimestamp("lens_created_at").toInstant();
        Map<String, PaperLens.AxisContent> raw = readJson(rs.getString("axes_json"), AXES_TYPE);
        Map<LensAxisType, PaperLens.AxisContent> typed = new EnumMap<>(LensAxisType.class);
        List<String> omitted = new ArrayList<>();
        for (Map.Entry<String, PaperLens.AxisContent> e : raw.entrySet()) {
            if (e.getKey() == null || e.getValue() == null) {
                continue;
            }
            try {
                typed.put(LensAxisType.valueOf(e.getKey()), e.getValue());
                if ("OMITTED_UNVERIFIED".equals(e.getValue().status())) {
                    omitted.add(e.getKey());
                }
            } catch (IllegalArgumentException ignored) {
                log.warn("Skipping unknown lens axis key '{}' for paperId={}", e.getKey(), paperId);
            }
        }
        var rep = new AuthorTrajectory.RepresentativePaper(
                paperId, rs.getString("title"), year, rs.getString("venue_raw"),
                rs.getInt("citation_count"), rs.getString("source_mode"), lensCreatedAt
        );
        var lens = new PaperLens(
                new PaperId(paperId), rs.getString("source_mode"), rs.getInt("schema_version"),
                new PromptVersion(rs.getString("prompt_version")), rs.getString("model_name"),
                typed, omitted, rs.getInt("prompt_tokens"), rs.getInt("completion_tokens"), lensCreatedAt
        );
        return new AnalyzedAuthorPaper(rep, lens);
    }

    private StoredTrajectory mapStoredTrajectory(ResultSet rs, int rowNum) throws SQLException {
        StoredPayload p = readJson(rs.getString("payload"), PAYLOAD_TYPE);
        return new StoredTrajectory(
                rs.getString("openalex_author_id"), rs.getString("prompt_version"),
                rs.getInt("schema_version"), rs.getString("source_fingerprint"),
                rs.getString("model_name"), p.overallEvolution(), p.papers(), p.shifts(),
                p.omittedShiftCount(), rs.getInt("prompt_tokens"), rs.getInt("completion_tokens"),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private <T> T readJson(String json, TypeReference<T> ref) {
        try {
            return objectMapper.readValue(json, ref);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to deserialize author trajectory JSON", ex);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize author trajectory JSON", ex);
        }
    }

    private record StoredPayload(
            String overallEvolution, List<AuthorTrajectory.RepresentativePaper> papers,
            List<AuthorTrajectory.TrajectoryShift> shifts, int omittedShiftCount
    ) {}
}
