-- V3: Update tasks table schema to match TaskEntity
-- Add missing columns and rename existing ones

-- Rename columns to match entity
ALTER TABLE tasks
    RENAME COLUMN task_id TO clickup_task_id;

ALTER TABLE tasks
    RENAME COLUMN title TO name;

-- Add new timestamp columns for ClickUp dates
ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS clickup_created_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS clickup_updated_at TIMESTAMP WITH TIME ZONE;

-- Add color columns for status and priority
ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS status_color VARCHAR(50);

ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS priority_color VARCHAR(50);

-- Drop old column that's no longer used
ALTER TABLE tasks
    DROP COLUMN IF EXISTS last_synced_event_occurred_at;

ALTER TABLE tasks
    DROP COLUMN IF EXISTS synced_at;

-- Update version column type to BIGINT for consistency
ALTER TABLE tasks
    ALTER COLUMN version TYPE BIGINT;

-- Set NOT NULL constraints on new timestamp columns after backfilling
-- For now, allow NULL since we're migrating existing data
-- In production, you'd backfill first, then add NOT NULL

-- Update existing rows to have default values for new columns
UPDATE tasks
SET
    clickup_created_at = COALESCE(clickup_created_at, created_at),
    clickup_updated_at = COALESCE(clickup_updated_at, updated_at)
WHERE clickup_created_at IS NULL OR clickup_updated_at IS NULL;

-- Now make them NOT NULL
ALTER TABLE tasks
    ALTER COLUMN clickup_created_at SET NOT NULL;

ALTER TABLE tasks
    ALTER COLUMN clickup_updated_at SET NOT NULL;

-- Add comments for new columns
COMMENT ON COLUMN tasks.clickup_task_id IS 'ClickUp task identifier - unique natural key';
COMMENT ON COLUMN tasks.name IS 'Task name/title from ClickUp';
COMMENT ON COLUMN tasks.clickup_created_at IS 'When the task was created in ClickUp';
COMMENT ON COLUMN tasks.clickup_updated_at IS 'When the task was last updated in ClickUp';
COMMENT ON COLUMN tasks.status_color IS 'Status color from ClickUp UI';
COMMENT ON COLUMN tasks.priority_color IS 'Priority color from ClickUp UI';

