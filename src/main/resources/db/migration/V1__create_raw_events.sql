-- V1: Create raw_events table for webhook event storage
-- This table stores ALL incoming webhook events with full idempotency guarantees

CREATE TABLE IF NOT EXISTS raw_events (
    id BIGSERIAL PRIMARY KEY,

    -- Idempotency key from ClickUp webhook
    event_id VARCHAR(255) NOT NULL UNIQUE,

    -- Event metadata
    event_type VARCHAR(100) NOT NULL,
    workspace_id VARCHAR(100) NOT NULL,
    task_id VARCHAR(100),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,

    -- Full webhook payload stored as JSONB for flexibility
    payload JSONB NOT NULL,

    -- Processing tracking
    received_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMP WITH TIME ZONE,
    retry_count INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,

    -- For dead letter queue tracking
    is_dlq BOOLEAN NOT NULL DEFAULT FALSE,
    dlq_reason TEXT,

    CONSTRAINT chk_retry_count CHECK (retry_count >= 0 AND retry_count <= 10)
);

-- Index for worker polling unprocessed events
CREATE INDEX idx_events_unprocessed
    ON raw_events(occurred_at ASC)
    WHERE processed_at IS NULL AND is_dlq = FALSE;

-- Index for querying events by task
CREATE INDEX idx_events_task_id
    ON raw_events(task_id, occurred_at DESC)
    WHERE task_id IS NOT NULL;

-- Index for workspace-level queries
CREATE INDEX idx_events_workspace
    ON raw_events(workspace_id, occurred_at DESC);

-- Index for DLQ monitoring
CREATE INDEX idx_events_dlq
    ON raw_events(is_dlq, received_at DESC)
    WHERE is_dlq = TRUE;

-- JSONB GIN index for flexible payload queries
CREATE INDEX idx_events_payload_gin
    ON raw_events USING GIN(payload);

COMMENT ON TABLE raw_events IS 'Immutable log of all webhook events received from ClickUp';
COMMENT ON COLUMN raw_events.event_id IS 'Unique identifier from X-ClickUp-Event-Id header - ensures idempotency';
COMMENT ON COLUMN raw_events.payload IS 'Full webhook JSON payload - preserved for audit and replay';
COMMENT ON INDEX idx_events_unprocessed IS 'Optimized for worker polling - partial index excludes processed/DLQ events';

