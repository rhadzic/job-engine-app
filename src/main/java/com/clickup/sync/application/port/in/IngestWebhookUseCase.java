package com.clickup.sync.application.port.in;

import com.clickup.sync.domain.model.RawEvent;

/**
 * Input port for ingesting webhook events.
 * This is the use case interface that adapters (controllers) will call.
 */
public interface IngestWebhookUseCase {

    /**
     * Ingest a webhook event from ClickUp.
     *
     * @param eventId Unique event identifier from X-ClickUp-Event-Id header
     * @param eventType Event type (e.g., "task.updated")
     * @param workspaceId Workspace identifier
     * @param taskId Task identifier (optional)
     * @param occurredAt ISO timestamp when event occurred at ClickUp
     * @param payload Full JSON payload as map
     * @return RawEvent entity with processing status
     */
    RawEvent ingest(
        String eventId,
        String eventType,
        String workspaceId,
        String taskId,
        java.time.Instant occurredAt,
        java.util.Map<String, Object> payload
    );

    /**
     * Check if event with given ID already exists (duplicate detection).
     *
     * @param eventId Event identifier
     * @return true if event already exists
     */
    boolean isDuplicate(String eventId);
}


