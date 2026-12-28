/*
 * @citelens-id: CL-LNS-AOU-005
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRepositoryAdapter
 * @citelens-role: Diff Lens 단일 배치 조회 및 lens_comparisons JSONB 캐시 영속 어댑터
 * @citelens-reqs: FR-403
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-005.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-003, CL-LNS-DOM-004, CL-LNS-DOM-010, CL-LNS-POU-005, CL-PPR-DOM-014, CL-SHR-DOM-001
 * @citelens-db-tables: papers, paper_lenses, lens_comparisons
 */
package com.citelens.lens.adapter.out.persistence;

import com.citelens.lens.application.port.out.DiffLensRepositoryPort;
import com.citelens.lens.domain.DiffLensComparison;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperLens;
import com.citelens.lens.domain.PromptVersion;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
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
public class JdbcDiffLensAdapter implements DiffLensRepositoryPort {
    private static final Logger log = LoggerFactory.getLogger(JdbcDiffLensAdapter.class);
    private static final TypeReference<Map<String, PaperLens.AxisContent>> AXES_TYPE = new TypeReference<>() {};
    private final JdbcTemplate jdbcTemplate;
    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;

    public JdbcDiffLensAdapter(JdbcTemplate jdbcTemplate, JdbcClient jdbcClient, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.jdbcClient = jdbcClient;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, PaperWithLatestLens> loadPapersAndLatestLenses(List<Long> paperIds) {
        Map<Long, PaperWithLatestLens> out = new LinkedHashMap<>();
        if (paperIds == null || paperIds.isEmpty()) {
            return out;
        }
        String sql = """
                SELECT p.id, p.title, p.published_year, p.venue_raw, p.review_status,
                       l.source_mode, l.schema_version, l.prompt_version, l.model_name,
                       l.axes_payload::text AS axes_json, l.prompt_tokens, l.completion_tokens,
                       l.created_at AS lens_created_at
                FROM papers p
                LEFT JOIN (
                    SELECT DISTINCT ON (paper_id)
                           paper_id, source_mode, schema_version, prompt_version, model_name,
                           axes_payload, prompt_tokens, completion_tokens, created_at
                    FROM paper_lenses
                    WHERE paper_id = ANY(?)
                    ORDER BY paper_id,
                             CASE WHEN source_mode = 'FULL_TEXT_VERIFIED' THEN 0 ELSE 1 END,
                             created_at DESC, id DESC
                ) l ON l.paper_id = p.id
                WHERE p.id = ANY(?) AND p.merged_into_id IS NULL
                """;
        Long[] idArr = paperIds.toArray(Long[]::new);
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(sql);
            Array arr = con.createArrayOf("bigint", idArr);
            ps.setArray(1, arr);
            ps.setArray(2, arr);
            return ps;
        }, rs -> {
            long id = rs.getLong("id");
            int yearRaw = rs.getInt("published_year");
            Integer year = rs.wasNull() ? null : yearRaw;
            PaperLens lens = rs.getString("source_mode") != null ? mapLens(id, rs) : null;
            out.put(id, new PaperWithLatestLens(
                    new PaperId(id), rs.getString("title"), year, rs.getString("venue_raw"),
                    ReviewStatus.valueOf(rs.getString("review_status")), lens
            ));
        });
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DiffLensComparison.DiffSynthesis> findCachedSynthesis(String comparisonHash) {
        return jdbcClient.sql("""
                SELECT comparison_hash, prompt_version, schema_version, model_name,
                       synthesis_json::text AS payload, prompt_tokens, completion_tokens, created_at
                FROM lens_comparisons
                WHERE comparison_hash = :hash
                LIMIT 1
                """)
                .param("hash", comparisonHash)
                .query(this::mapSynthesis)
                .optional();
    }

    @Override
    @Transactional
    public void saveSynthesis(
            String comparisonHash, List<Long> sortedPaperIds, DiffLensComparison.DiffSynthesis synthesis
    ) {
        String payload = writePayload(new StoredPayload(
                synthesis.executiveSummary(), synthesis.consensus(),
                synthesis.conflicts(), synthesis.researchGaps()
        ));
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                    INSERT INTO lens_comparisons (
                        comparison_hash, paper_ids, prompt_version, schema_version,
                        synthesis_json, model_name, prompt_tokens, completion_tokens, created_at
                    ) VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?)
                    ON CONFLICT (comparison_hash) DO NOTHING
                    """);
            ps.setString(1, comparisonHash);
            ps.setArray(2, con.createArrayOf("bigint", sortedPaperIds.toArray(Long[]::new)));
            ps.setString(3, synthesis.promptVersion());
            ps.setShort(4, (short) synthesis.schemaVersion());
            ps.setString(5, payload);
            ps.setString(6, synthesis.modelName());
            ps.setInt(7, synthesis.promptTokens());
            ps.setInt(8, synthesis.completionTokens());
            ps.setTimestamp(9, Timestamp.from(synthesis.createdAt()));
            return ps;
        });
    }

    private PaperLens mapLens(long paperId, ResultSet rs) throws SQLException {
        Map<String, PaperLens.AxisContent> raw = readAxes(rs.getString("axes_json"));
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
        return new PaperLens(
                new PaperId(paperId), rs.getString("source_mode"), rs.getInt("schema_version"),
                new PromptVersion(rs.getString("prompt_version")), rs.getString("model_name"),
                typed, omitted, rs.getInt("prompt_tokens"), rs.getInt("completion_tokens"),
                rs.getTimestamp("lens_created_at").toInstant()
        );
    }

    private DiffLensComparison.DiffSynthesis mapSynthesis(ResultSet rs, int rowNum) throws SQLException {
        StoredPayload payload = readPayload(rs.getString("payload"));
        return new DiffLensComparison.DiffSynthesis(
                rs.getString("comparison_hash"), rs.getString("prompt_version"),
                rs.getInt("schema_version"), rs.getString("model_name"),
                payload.executiveSummary(), payload.consensus(), payload.conflicts(),
                payload.researchGaps(), true, rs.getInt("prompt_tokens"),
                rs.getInt("completion_tokens"), rs.getTimestamp("created_at").toInstant()
        );
    }

    private Map<String, PaperLens.AxisContent> readAxes(String json) {
        try {
            return objectMapper.readValue(json, AXES_TYPE);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to deserialize lens axes", ex);
        }
    }

    private StoredPayload readPayload(String json) {
        try {
            return objectMapper.readValue(json, StoredPayload.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to deserialize diff synthesis", ex);
        }
    }

    private String writePayload(StoredPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize diff synthesis", ex);
        }
    }

    private record StoredPayload(
            String executiveSummary,
            List<DiffLensComparison.SynthesisItem> consensus,
            List<DiffLensComparison.SynthesisItem> conflicts,
            List<DiffLensComparison.SynthesisItem> researchGaps
    ) {}
}
