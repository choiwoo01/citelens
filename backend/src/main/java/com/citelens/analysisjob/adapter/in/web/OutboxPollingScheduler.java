/*
 * @citelens-id: CL-JOB-AIN-003
 * @citelens-feature: analysisjob
 * @citelens-layer: adapter-in
 * @citelens-pattern: SchedulerAdapter
 * @citelens-role: Outbox READY 이벤트 주기 폴링 스케줄러(테스트 프로필 비활성)
 * @citelens-reqs: FR-502, NFR-05
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-AIN-003.md
 * @citelens-depends-on: CL-JOB-PIN-003
 */
package com.citelens.analysisjob.adapter.in.web;

import com.citelens.analysisjob.application.port.in.ProcessOutboxBatchUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "citelens.jobs.poller-enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPollingScheduler {
    private final ProcessOutboxBatchUseCase processOutboxBatchUseCase;

    public OutboxPollingScheduler(ProcessOutboxBatchUseCase processOutboxBatchUseCase) {
        this.processOutboxBatchUseCase = processOutboxBatchUseCase;
    }

    @Scheduled(fixedDelayString = "${citelens.jobs.poll-interval-ms:2000}")
    public void poll() {
        processOutboxBatchUseCase.processNextBatch(5);
    }
}
