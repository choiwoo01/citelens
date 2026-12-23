/*
 * @citelens-id: CL-LNS-AOU-001
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRepositoryAdapter
 * @citelens-role: paper_lenses JSONB(검증·누락 축 복원), 본문 후보 조회 및 완료 작업 영속 어댑터
 * @citelens-reqs: FR-401, FR-402, FR-502, NFR-03
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-001.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-003, CL-LNS-DOM-004, CL-LNS-DOM-005, CL-LNS-DOM-009, CL-LNS-PIN-002, CL-LNS-POU-001, CL-LNS-POU-002, CL-PPR-DOM-012, CL-PPR-DOM-014, CL-SHR-DOM-001
 * @citelens-db-tables: paper_lenses, papers, paper_external_ids, analysis_jobs
 */
package com.citelens.lens.adapter.out.persistence;

import com.citelens.lens.application.port.in.ExtractAbstractLensUseCase.JobReceipt;
import com.citelens.lens.application.port.out.LensPaperSourcePort;
import com.citelens.lens.application.port.out.PaperLensRepositoryPort;
import com.citelens.lens.domain.FullTextCandidate;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperAbstractSnapshot;
import com.citelens.lens.domain.PaperLens;
import com.citelens.lens.domain.PromptVersion;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcPaperLensAdapter implements PaperLensRepositoryPort, LensPaperSourcePort {
    private static final TypeReference<Map<String, PaperLens.AxisContent>> AXES_TYPE = new TypeReference<>() {};
    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;

    public JdbcPaperLensAdapter(JdbcClient jdbcClient, ObjectMapper objectMapper) {
        this.jdbcClient = jdbcClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<PaperAbstractSnapshot> findAbstract(PaperId paperId) {
        return jdbcClient.sql("""
                SELECT id, title, abstract_text, review_status FROM papers
                WHERE id = :paperId AND merged_into_id IS NULL AND abstract_text IS NOT NULL AND btrim(abstract_text) <> ''
                """)
                .param("paperId", paperId.value())
                .query((rs, rn) -> new PaperAbstractSnapshot(
                        new PaperId(rs.getLong("id")), rs.getString("title"),
                        rs.getString("abstract_text"), ReviewStatus.valueOf(rs.getString("review_status"))
                )).optional();
    }

    @Override
    public Optional<FullTextCandidate> findFullTextCandidate(PaperId paperId) {
        return jdbcClient.sql("""
                SELECT p.id, p.title, p.abstract_text, p.review_status, p.domain_profile,
                       p.is_open_access, p.oa_pdf_url, p.oa_license, e.external_id AS pmcid
                FROM papers p
                LEFT JOIN paper_external_ids e ON e.paper_id = p.id AND e.id_type = 'PMCID'
                WHERE p.id = :paperId AND p.merged_into_id IS NULL
                LIMIT 1
                """)
                .param("paperId", paperId.value())
                .query((rs, rn) -> new FullTextCandidate(
                        new PaperId(rs.getLong("id")), rs.getString("title"), rs.getString("abstract_text"),
                        ReviewStatus.valueOf(rs.getString("review_status")),
                        DomainProfile.valueOf(rs.getString("domain_profile")),
                        rs.getBoolean("is_open_access"), rs.getString("oa_pdf_url"),
                        rs.getString("oa_license"), rs.getString("pmcid")
                )).optional();
    }

    @Override
    public Optional<PaperLens> findLatest(PaperId paperId, String promptVersionOrNull) {
        boolean hasPv = promptVersionOrNull != null && !promptVersionOrNull.isBlank();
        String sql = "SELECT paper_id, source_mode, schema_version, prompt_version, model_name, "
                + "axes_payload::text AS axes_json, prompt_tokens, completion_tokens, created_at "
                + "FROM paper_lenses WHERE paper_id = :paperId"
                + (hasPv ? " AND prompt_version = :pv" : "")
                + " ORDER BY created_at DESC LIMIT 1";
        JdbcClient.StatementSpec spec = jdbcClient.sql(sql).param("paperId", paperId.value());
        if (hasPv) {
            spec = spec.param("pv", promptVersionOrNull.trim());
        }
        return spec.query(this::mapLens).optional();
    }

    @Override
    @Transactional
    public void saveLens(PaperLens lens) {
        int verifiedCount = (int) lens.axes().values().stream()
                .filter(a -> "VERIFIED".equals(a.status())).count();
        jdbcClient.sql("""
                INSERT INTO paper_lenses (
                    paper_id, source_mode, schema_version, prompt_version, axes_payload,
                    verified_axis_count, upgrade_pending, model_name, prompt_tokens, completion_tokens, created_at
                ) VALUES (
                    :paperId, :sourceMode, :schemaVer, :promptVer, CAST(:axesJson AS jsonb),
                    :verifiedCount, :upgradePending, :modelName, :promptTokens, :completionTokens, :ts
                ) ON CONFLICT (paper_id, source_mode, schema_version, prompt_version)
                DO UPDATE SET axes_payload = EXCLUDED.axes_payload,
                              verified_axis_count = EXCLUDED.verified_axis_count,
                              upgrade_pending = EXCLUDED.upgrade_pending,
                              model_name = EXCLUDED.model_name,
                              prompt_tokens = EXCLUDED.prompt_tokens,
                              completion_tokens = EXCLUDED.completion_tokens,
                              created_at = EXCLUDED.created_at
                """)
                .param("paperId", lens.paperId().value())
                .param("sourceMode", lens.sourceMode())
                .param("schemaVer", lens.schemaVersion())
                .param("promptVer", lens.promptVersion().value())
                .param("axesJson", writeJson(lens.axes()))
                .param("verifiedCount", verifiedCount)
                .param("upgradePending", "ABSTRACT_ONLY".equals(lens.sourceMode()))
                .param("modelName", lens.modelName())
                .param("promptTokens", lens.promptTokens())
                .param("completionTokens", lens.completionTokens())
                .param("ts", Timestamp.from(lens.createdAt()))
                .update();
    }

    @Override
    public Optional<JobReceipt> findCompletedJob(
            PaperId paperId, String targetMode, int schemaVersion, String promptVersion
    ) {
        return jdbcClient.sql("""
                SELECT job_id, paper_id, target_mode, schema_version, prompt_version, status,
                       retry_count, last_error_code, created_at, updated_at
                FROM analysis_jobs
                WHERE paper_id = :paperId AND target_mode = :mode
                  AND schema_version = :sv AND prompt_version = :pv AND status = 'DONE'
                """)
                .param("paperId", paperId.value()).param("mode", targetMode)
                .param("sv", schemaVersion).param("pv", promptVersion)
                .query(this::mapJob).optional();
    }

    @Override
    @Transactional
    public JobReceipt saveLensAndCompletedJob(PaperLens lens, UUID jobId, String targetMode, Instant now) {
        saveLens(lens);
        Timestamp ts = Timestamp.from(now);
        jdbcClient.sql("""
                INSERT INTO analysis_jobs (
                    job_id, paper_id, target_mode, schema_version, prompt_version,
                    status, retry_count, created_at, updated_at
                ) VALUES (
                    :jobId, :paperId, :targetMode, :schemaVer, :promptVer,
                    'DONE', 0, :ts, :ts
                ) ON CONFLICT (paper_id, target_mode, schema_version, prompt_version)
                DO UPDATE SET status = 'DONE', updated_at = :ts
                """)
                .param("jobId", jobId).param("paperId", lens.paperId().value())
                .param("targetMode", targetMode).param("schemaVer", lens.schemaVersion())
                .param("promptVer", lens.promptVersion().value()).param("ts", ts)
                .update();
        return findCompletedJob(lens.paperId(), targetMode, lens.schemaVersion(), lens.promptVersion().value())
                .orElse(new JobReceipt(jobId, lens.paperId().value(), targetMode, lens.schemaVersion(),
                        lens.promptVersion().value(), "DONE", 0, null, now, now));
    }

    private PaperLens mapLens(ResultSet rs, int rowNum) throws SQLException {
        Map<String, PaperLens.AxisContent> raw = readAxes(rs.getString("axes_json"));
        Map<LensAxisType, PaperLens.AxisContent> typed = new EnumMap<>(LensAxisType.class);
        List<String> omitted = new ArrayList<>();
        for (Map.Entry<String, PaperLens.AxisContent> e : raw.entrySet()) {
            typed.put(LensAxisType.valueOf(e.getKey()), e.getValue());
            if ("OMITTED_UNVERIFIED".equals(e.getValue().status())) {
                omitted.add(e.getKey());
            }
        }
        return new PaperLens(
                new PaperId(rs.getLong("paper_id")), rs.getString("source_mode"),
                rs.getInt("schema_version"), new PromptVersion(rs.getString("prompt_version")),
                rs.getString("model_name"), typed, omitted,
                rs.getInt("prompt_tokens"), rs.getInt("completion_tokens"),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private JobReceipt mapJob(ResultSet rs, int rowNum) throws SQLException {
        return new JobReceipt(
                rs.getObject("job_id", UUID.class), rs.getLong("paper_id"),
                rs.getString("target_mode"), rs.getInt("schema_version"),
                rs.getString("prompt_version"), rs.getString("status"),
                rs.getInt("retry_count"), rs.getString("last_error_code"),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant()
        );
    }

    private String writeJson(Map<LensAxisType, PaperLens.AxisContent> axes) {
        try {
            return objectMapper.writeValueAsString(axes);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize lens axes", ex);
        }
    }

    private Map<String, PaperLens.AxisContent> readAxes(String json) {
        try {
            return objectMapper.readValue(json, AXES_TYPE);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to deserialize lens axes", ex);
        }
    }
}
