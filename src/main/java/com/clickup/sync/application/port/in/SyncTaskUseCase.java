package com.clickup.sync.application.port.in;

import com.clickup.sync.domain.model.Task;

/**
 * Use case for syncing tasks from ClickUp API to local database.
 * Processes raw events and maintains current state projection.
 */
public interface SyncTaskUseCase {

    /**
     * Sync a single task from ClickUp API.
     *
     * @param taskId ClickUp task ID to sync
     * @param eventId The event that triggered this sync (for traceability)
     * @return Synced task entity
     */
    Task syncTask(String taskId, String eventId);

    /**
     * Mark a raw event as processed.
     *
     * @param eventId Event ID to mark as processed
     */
    void markEventProcessed(String eventId);

    /**
     * Mark a raw event as failed after max retries.
     *
     * @param eventId Event ID to mark as failed
     * @param errorMessage Error details
     */
    void markEventFailed(String eventId, String errorMessage);
}

