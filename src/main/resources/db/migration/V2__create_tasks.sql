-- V2: Create tasks table for current state projection
-- This table maintains the latest synchronized state from ClickUp

CREATE TABLE IF NOT EXISTS tasks (
    id BIGSERIAL PRIMARY KEY,

    -- ClickUp identifiers (natural key)
    task_id VARCHAR(255) NOT NULL UNIQUE,
    workspace_id VARCHAR(100) NOT NULL,

    -- Core task fields
    title VARCHAR(500) NOT NULL,
    description TEXT,
    status VARCHAR(100) NOT NULL,
    priority VARCHAR(50),

    -- Assignees stored as JSONB array for flexibility
    assignees JSONB,

    -- Tags stored as JSONB array
    tags JSONB,

    -- Custom fields stored as JSONB for schema flexibility
    custom_fields JSONB,

    -- Audit timestamps
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    -- Soft delete support
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP WITH TIME ZONE,

    -- Optimistic locking for concurrent updates
    version INTEGER NOT NULL DEFAULT 1,

    -- Last synchronized event timestamp (for out-of-order handling)
    last_synced_event_occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,

    -- Local tracking
    synced_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_version CHECK (version > 0),
    CONSTRAINT chk_deleted CHECK (
        (is_deleted = FALSE AND deleted_at IS NULL) OR
        (is_deleted = TRUE AND deleted_at IS NOT NULL)
    )
);

-- Primary query index: list tasks by workspace and status
CREATE INDEX idx_tasks_workspace_status
    ON tasks(workspace_id, status, updated_at DESC)
    WHERE is_deleted = FALSE;

-- Query: list tasks updated since timestamp
CREATE INDEX idx_tasks_updated_at
    ON tasks(updated_at DESC)
    WHERE is_deleted = FALSE;

-- Query: workspace-level filtering
CREATE INDEX idx_tasks_workspace
    ON tasks(workspace_id, updated_at DESC)
    WHERE is_deleted = FALSE;

-- Optimistic locking support
CREATE INDEX idx_tasks_version
    ON tasks(task_id, version);

-- GIN indexes for JSONB searches
CREATE INDEX idx_tasks_assignees_gin
    ON tasks USING GIN(assignees);

CREATE INDEX idx_tasks_tags_gin
    ON tasks USING GIN(tags);

CREATE INDEX idx_tasks_custom_fields_gin
    ON tasks USING GIN(custom_fields);

-- Deleted tasks tracking (for audit)
CREATE INDEX idx_tasks_deleted
    ON tasks(deleted_at DESC)
    WHERE is_deleted = TRUE;

COMMENT ON TABLE tasks IS 'Current state projection of ClickUp tasks - synchronized via webhook events and backfill';
COMMENT ON COLUMN tasks.task_id IS 'ClickUp task identifier - unique natural key';
COMMENT ON COLUMN tasks.version IS 'Optimistic locking version - incremented on each update';
COMMENT ON COLUMN tasks.last_synced_event_occurred_at IS 'Timestamp from the last processed event - used to ignore out-of-order events';
COMMENT ON COLUMN tasks.is_deleted IS 'Soft delete flag - preserves audit trail';
COMMENT ON INDEX idx_tasks_workspace_status IS 'Optimized for: List tasks by workspace_id and status';
COMMENT ON INDEX idx_tasks_updated_at IS 'Optimized for: List tasks updated since timestamp';

