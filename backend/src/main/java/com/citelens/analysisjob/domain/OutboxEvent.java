/*
 * @citelens-id: CL-JOB-DOM-004
 * @citelens-feature: analysisjob
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: Transactional Outbox 이벤트 불변 record
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-DOM-004.md
 * @citelens-depends-on: none
 */
package com.citelens.analysisjob.domain;

import java.time.Instant;

public record OutboxEvent(
        long id,
        String aggregateType,
        String aggregateId,
        String eventType,
        String payloadJson,
        String status,
        Instant createdAt,
        Instant publishedAt
) {}
