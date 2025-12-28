package com.clickup.sync.application.port.in;

import java.time.Instant;

/**
 * Use case for backfilling tasks from ClickUp API.
 * Used to sync tasks that were missed due to downtime or webhook failures.
 */
public interface BackfillTasksUseCase {

    /**
     * Backfill tasks for a workspace that were updated since a given timestamp.
     *
     * @param workspaceId Workspace to backfill
     * @param updatedSince Only sync tasks updated after this timestamp
     * @param limit Maximum number of tasks to sync in this batch
     * @return Number of tasks synced
     */
    int backfillTasks(String workspaceId, Instant updatedSince, int limit);

    /**
     * Get backfill status/statistics.
     */
    BackfillStatus getStatus();

    /**
     * Backfill status information.
     */
    record BackfillStatus(
        boolean inProgress,
        int totalSynced,
        Instant lastSyncedAt,
        String lastError
    ) {}
}

