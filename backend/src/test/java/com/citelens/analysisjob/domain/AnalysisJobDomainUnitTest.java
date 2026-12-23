package com.citelens.analysisjob.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AnalysisJobDomainUnitTest {

    @Test
    void computesExponentialBackoffAndTransitionsToDlqAfterMaxRetries() {
        Instant t0 = Instant.parse("2026-12-23T12:00:00Z");
        AnalysisJob job = new AnalysisJob(
                UUID.randomUUID(), new PaperId(10L), TargetMode.FULL_TEXT, 1, "lens-v1.0",
                JobStatus.PROCESSING, 0, t0.plusSeconds(90), t0, null, null, t0, t0
        );

        var f1 = job.computeFailureTransition(3, "EXTERNAL_LLM_ERROR", "429", t0);
        assertThat(f1.nextStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(f1.nextRetryCount()).isEqualTo(1);
        assertThat(f1.nextRetryAt()).isEqualTo(t0.plusSeconds(10));

        AnalysisJob after1 = new AnalysisJob(
                job.jobId(), job.paperId(), job.targetMode(), 1, "lens-v1.0",
                f1.nextStatus(), f1.nextRetryCount(), null, f1.nextRetryAt(), f1.errorCode(), f1.errorDetail(), t0, t0
        );
        var f2 = after1.computeFailureTransition(3, "EXTERNAL_LLM_ERROR", "429", t0);
        assertThat(f2.nextRetryAt()).isEqualTo(t0.plusSeconds(30));

        AnalysisJob after2 = new AnalysisJob(
                job.jobId(), job.paperId(), job.targetMode(), 1, "lens-v1.0",
                f2.nextStatus(), f2.nextRetryCount(), null, f2.nextRetryAt(), f2.errorCode(), f2.errorDetail(), t0, t0
        );
        var f3 = after2.computeFailureTransition(3, "EXTERNAL_LLM_ERROR", "429", t0);
        assertThat(f3.nextRetryAt()).isEqualTo(t0.plusSeconds(90));

        AnalysisJob after3 = new AnalysisJob(
                job.jobId(), job.paperId(), job.targetMode(), 1, "lens-v1.0",
                f3.nextStatus(), f3.nextRetryCount(), null, f3.nextRetryAt(), f3.errorCode(), f3.errorDetail(), t0, t0
        );
        var f4 = after3.computeFailureTransition(3, "EXTERNAL_LLM_ERROR", "429", t0);
        assertThat(f4.nextStatus()).isEqualTo(JobStatus.DLQ);
        assertThat(f4.nextRetryCount()).isEqualTo(3);
    }
}
