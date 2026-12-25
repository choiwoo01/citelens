/*
 * @citelens-id: CL-JOB-AOU-001
 * @citelens-feature: analysisjob
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRepositoryAdapter
 * @citelens-role: analysis_jobs·outbox_events 원자 등록·SKIP LOCKED·Lease 회수·Fencing 어댑터
 * @citelens-reqs: FR-502, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-AOU-001.md
 * @citelens-depends-on: CL-JOB-DOM-001, CL-JOB-DOM-002, CL-JOB-DOM-003, CL-JOB-DOM-004, CL-JOB-POU-001, CL-PPR-DOM-014, CL-SHR-DOM-001
 * @citelens-db-tables: analysis_jobs, outbox_events, papers
 */
package com.citelens.analysisjob.adapter.out.persistence;

import com.citelens.analysisjob.application.port.out.AnalysisJobRepositoryPort;
import com.citelens.analysisjob.domain.AnalysisJob;
import com.citelens.analysisjob.domain.JobStatus;
import com.citelens.analysisjob.domain.OutboxEvent;
import com.citelens.analysisjob.domain.TargetMode;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcAnalysisJobOutboxAdapter implements AnalysisJobRepositoryPort {
    private static final long STALE_PENDING_THRESHOLD_SECONDS = 60L;
    private static final String JOB_COLS = """
            job_id, paper_id, target_mode, schema_version, prompt_version, status,
            retry_count, locked_until, next_retry_at, last_error_code, last_error_detail, created_at, updated_at
            """;

    private final JdbcClient jdbcClient;

    public JdbcAnalysisJobOutboxAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<ReviewStatus> findPaperReviewStatus(PaperId paperId) {
        return jdbcClient.sql("SELECT review_status FROM papers WHERE id = :id AND merged_into_id IS NULL")
                .param("id", paperId.value())
                .query((rs, rn) -> ReviewStatus.valueOf(rs.getString("review_status")))
                .optional();
    }

    @Override
    public Optional<AnalysisJob> findById(UUID jobId) {
        return jdbcClient.sql("SELECT " + JOB_COLS + " FROM analysis_jobs WHERE job_id = :jobId")
                .param("jobId", jobId)
                .query(this::mapJob)
                .optional();
    }

    @Override
    @Transactional
    public EnqueueRecord enqueueJobAndOutboxAtomic(
            UUID jobId, PaperId paperId, TargetMode mode, int schemaVersion, String promptVersion, Instant now
    ) {
        Timestamp ts = Timestamp.from(now);
        int inserted = jdbcClient.sql("""
                INSERT INTO analysis_jobs (
                    job_id, paper_id, target_mode, schema_version, prompt_version,
                    status, retry_count, next_retry_at, created_at, updated_at
                ) VALUES (
                    :jobId, :paperId, :mode, :sv, :pv, 'PENDING', 0, :ts, :ts, :ts
                ) ON CONFLICT (paper_id, target_mode, schema_version, prompt_version) DO NOTHING
                """)
                .param("jobId", jobId).param("paperId", paperId.value()).param("mode", mode.name())
                .param("sv", schemaVersion).param("pv", promptVersion).param("ts", ts)
                .update();
        if (inserted == 1) {
            insertOutboxEvent(jobId, paperId.value(), mode.name(), ts);
        }
        AnalysisJob job = jdbcClient.sql("SELECT " + JOB_COLS + """
                 FROM analysis_jobs
                 WHERE paper_id = :paperId AND target_mode = :mode
                   AND schema_version = :sv AND prompt_version = :pv
                """)
                .param("paperId", paperId.value()).param("mode", mode.name())
                .param("sv", schemaVersion).param("pv", promptVersion)
                .query(this::mapJob)
                .single();
        return new EnqueueRecord(job, inserted == 1);
    }

    @Override
    @Transactional
    public int recoverExpiredLeases(Instant now) {
        Timestamp ts = Timestamp.from(now);
        Timestamp stalePendingCutoff = Timestamp.from(now.minusSeconds(STALE_PENDING_THRESHOLD_SECONDS));
        List<RecoveredRef> recovered = jdbcClient.sql("""
                UPDATE analysis_jobs
                SET status = 'PENDING', locked_until = NULL, updated_at = :ts
                WHERE (status = 'PROCESSING' AND locked_until < :ts)
                   OR (status = 'FAILED' AND next_retry_at <= :ts)
                   OR (status = 'PENDING'
                       AND updated_at < :stalePendingCutoff
                       AND NOT EXISTS (
                           SELECT 1 FROM outbox_events oe
                           WHERE oe.aggregate_id = analysis_jobs.job_id::text
                             AND oe.status = 'READY'
                       ))
                RETURNING job_id, paper_id, target_mode
                """)
                .param("ts", ts)
                .param("stalePendingCutoff", stalePendingCutoff)
                .query((rs, rn) -> new RecoveredRef(
                        rs.getObject("job_id", UUID.class), rs.getLong("paper_id"), rs.getString("target_mode")
                ))
                .list();
        for (RecoveredRef ref : recovered) {
            insertOutboxEvent(ref.jobId(), ref.paperId(), ref.targetMode(), ts);
        }
        return recovered.size();
    }

    @Override
    @Transactional
    public List<OutboxEvent> claimReadyOutboxEvents(int limit, Instant now) {
        List<OutboxEvent> events = jdbcClient.sql("""
                SELECT id, aggregate_type, aggregate_id, event_type,
                       payload::text AS payload_json, status, created_at, published_at
                FROM outbox_events
                WHERE status = 'READY'
                ORDER BY created_at ASC, id ASC
                LIMIT :limit
                FOR UPDATE SKIP LOCKED
                """)
                .param("limit", limit)
                .query(this::mapOutbox)
                .list();
        if (!events.isEmpty()) {
            Timestamp ts = Timestamp.from(now);
            for (OutboxEvent ev : events) {
                jdbcClient.sql("UPDATE outbox_events SET status = 'PUBLISHED', published_at = :ts WHERE id = :id")
                        .param("ts", ts).param("id", ev.id()).update();
            }
        }
        return events;
    }

    @Override
    @Transactional
    public Optional<AnalysisJob> acquireLease(UUID jobId, Instant now, Instant lockedUntil) {
        return jdbcClient.sql("""
                UPDATE analysis_jobs
                SET status = 'PROCESSING', locked_until = :lockedUntil, updated_at = :now
                WHERE job_id = :jobId AND status IN ('PENDING', 'FAILED')
                RETURNING """ + " " + JOB_COLS)
                .param("jobId", jobId)
                .param("now", Timestamp.from(now))
                .param("lockedUntil", Timestamp.from(lockedUntil))
                .query(this::mapJob)
                .optional();
    }

    @Override
    @Transactional
    public boolean completeJobWithFencing(UUID jobId, JobStatus finalStatus, Instant now) {
        int updated = jdbcClient.sql("""
                UPDATE analysis_jobs
                SET status = :status, locked_until = NULL, updated_at = :now
                WHERE job_id = :jobId AND status = 'PROCESSING' AND locked_until > :now
                """)
                .param("jobId", jobId).param("status", finalStatus.name()).param("now", Timestamp.from(now))
                .update();
        return updated == 1;
    }

    @Override
    @Transactional
    public boolean failOrDlqJobWithFencing(
            UUID jobId, JobStatus nextStatus, int retryCount, Instant nextRetryAt,
            String errorCode, String errorDetail, Instant now
    ) {
        int updated = jdbcClient.sql("""
                UPDATE analysis_jobs
                SET status = :status, retry_count = :retryCount, locked_until = NULL,
                    next_retry_at = :nextRetryAt, last_error_code = :errCode,
                    last_error_detail = :errDetail, updated_at = :now
                WHERE job_id = :jobId AND status = 'PROCESSING' AND locked_until > :now
                """)
                .param("jobId", jobId).param("status", nextStatus.name()).param("retryCount", retryCount)
                .param("nextRetryAt", Timestamp.from(nextRetryAt)).param("errCode", errorCode)
                .param("errDetail", errorDetail).param("now", Timestamp.from(now))
                .update();
        return updated == 1;
    }

    private void insertOutboxEvent(UUID jobId, long paperId, String mode, Timestamp ts) {
        String payload = "{\"jobId\":\"" + jobId + "\",\"paperId\":" + paperId + ",\"targetMode\":\"" + mode + "\"}";
        jdbcClient.sql("""
                INSERT INTO outbox_events (aggregate_type, aggregate_id, event_type, payload, status, created_at)
                VALUES ('ANALYSIS_JOB', :aggId, 'LENS_ANALYSIS_REQUESTED', CAST(:payload AS jsonb), 'READY', :ts)
                """)
                .param("aggId", jobId.toString()).param("payload", payload).param("ts", ts).update();
    }

    private AnalysisJob mapJob(ResultSet rs, int rowNum) throws SQLException {
        Timestamp lockTs = rs.getTimestamp("locked_until");
        Timestamp nextTs = rs.getTimestamp("next_retry_at");
        return new AnalysisJob(
                rs.getObject("job_id", UUID.class), new PaperId(rs.getLong("paper_id")),
                TargetMode.valueOf(rs.getString("target_mode")), rs.getInt("schema_version"),
                rs.getString("prompt_version"), JobStatus.valueOf(rs.getString("status")),
                rs.getInt("retry_count"), lockTs != null ? lockTs.toInstant() : null,
                nextTs != null ? nextTs.toInstant() : null, rs.getString("last_error_code"),
                rs.getString("last_error_detail"), rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private OutboxEvent mapOutbox(ResultSet rs, int rowNum) throws SQLException {
        Timestamp pubTs = rs.getTimestamp("published_at");
        return new OutboxEvent(
                rs.getLong("id"), rs.getString("aggregate_type"), rs.getString("aggregate_id"),
                rs.getString("event_type"), rs.getString("payload_json"), rs.getString("status"),
                rs.getTimestamp("created_at").toInstant(), pubTs != null ? pubTs.toInstant() : null
        );
    }

    private record RecoveredRef(UUID jobId, long paperId, String targetMode) {}
}
