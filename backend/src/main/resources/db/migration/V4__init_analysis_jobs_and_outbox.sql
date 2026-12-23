-- @citelens-id: CL-JOB-SQL-001
-- @citelens-feature: analysisjob
-- @citelens-layer: migration
-- @citelens-role: analysis_jobs Short-Lock/Lease 상태 및 outbox_events 비동기 발행 테이블 생성
-- @citelens-reqs: FR-502, NFR-03, NFR-05
-- @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-SQL-001.md
-- @citelens-depends-on: CL-PPR-SQL-001
-- @citelens-db-tables: analysis_jobs, outbox_events

-- Idempotent async analysis job tracking with Short-Lock + DB Lease (ADR-003, ADR-004, FR-502)
CREATE TABLE analysis_jobs (
    job_id              UUID            PRIMARY KEY,
    paper_id            BIGINT          NOT NULL REFERENCES papers(id) ON DELETE CASCADE,
    target_mode         VARCHAR(25)     NOT NULL
                                        CHECK (target_mode IN ('FULL_TEXT', 'ABSTRACT_FALLBACK')),
    schema_version      SMALLINT        NOT NULL CHECK (schema_version >= 1),
    prompt_version      VARCHAR(64)     NOT NULL,
    status              VARCHAR(20)     NOT NULL DEFAULT 'PENDING'
                                        CHECK (status IN ('PENDING', 'PROCESSING', 'DONE', 'PARTIAL', 'FAILED', 'DLQ')),
    retry_count         SMALLINT        NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    locked_until        TIMESTAMPTZ,
    next_retry_at       TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    last_error_code     VARCHAR(100),
    last_error_detail   TEXT,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_analysis_jobs_idempotency UNIQUE (paper_id, target_mode, schema_version, prompt_version)
);

-- Worker retry scan index
CREATE INDEX idx_analysis_jobs_status_retry
    ON analysis_jobs (status, next_retry_at);

-- Partial index for recovering expired worker leases after crash (FR-502)
CREATE INDEX idx_analysis_jobs_processing_lease
    ON analysis_jobs (locked_until)
    WHERE status = 'PROCESSING';

-- Transactional Outbox table polled with FOR UPDATE SKIP LOCKED (ADR-003)
CREATE TABLE outbox_events (
    id                  BIGSERIAL       PRIMARY KEY,
    aggregate_type      VARCHAR(64)     NOT NULL,
    aggregate_id        VARCHAR(128)    NOT NULL,
    event_type          VARCHAR(64)     NOT NULL,
    payload             JSONB           NOT NULL,
    status              VARCHAR(20)     NOT NULL DEFAULT 'READY'
                                        CHECK (status IN ('READY', 'PUBLISHED', 'FAILED')),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    published_at        TIMESTAMPTZ
);

-- Partial index keeping SKIP LOCKED polling fast on active READY rows
CREATE INDEX idx_outbox_events_ready
    ON outbox_events (created_at ASC, id ASC)
    WHERE status = 'READY';
