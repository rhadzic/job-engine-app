package com.clickup.sync.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * DTO for incoming ClickUp webhook events.
 * Maps to the structure defined in study case Appendix B.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookEventRequest {

    @JsonProperty("event_id")
    private String eventId;

    @JsonProperty("event_type")
    private String eventType;

    @JsonProperty("workspace_id")
    private String workspaceId;

    @JsonProperty("task_id")
    private String taskId;

    @JsonProperty("occurred_at")
    private Instant occurredAt;

    @JsonProperty("delivery_attempt")
    private Integer deliveryAttempt;

    @JsonProperty("actor")
    private Map<String, Object> actor;

    @JsonProperty("changes")
    private Map<String, Object> changes;

    // Getters
    public String getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public String getTaskId() {
        return taskId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Integer getDeliveryAttempt() {
        return deliveryAttempt;
    }

    public Map<String, Object> getActor() {
        return actor;
    }

    public Map<String, Object> getChanges() {
        return changes;
    }

    /**
     * Get full payload as map for storage in JSONB
     */
    public Map<String, Object> toPayloadMap() {
        return Map.of(
            "event_id", eventId != null ? eventId : "",
            "event_type", eventType != null ? eventType : "",
            "workspace_id", workspaceId != null ? workspaceId : "",
            "task_id", taskId != null ? taskId : "",
            "occurred_at", occurredAt != null ? occurredAt.toString() : "",
            "delivery_attempt", deliveryAttempt != null ? deliveryAttempt : 0,
            "actor", actor != null ? actor : Map.of(),
            "changes", changes != null ? changes : Map.of()
        );
    }
}


