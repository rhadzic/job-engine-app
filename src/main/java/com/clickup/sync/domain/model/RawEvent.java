package com.clickup.sync.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * Domain entity representing a raw webhook event.
 * Immutable audit log of all received events.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RawEvent {

    private Long id;
    private String eventId;
    private String eventType;
    private String workspaceId;
    private String taskId;
    private Instant occurredAt;

    private Map<String, Object> payload;

    private Instant receivedAt;
    private Instant processedAt;
    private Integer retryCount;
    private String lastError;

    private boolean dlq;
    private String dlqReason;

    // Getters
    public Long getId() {
        return id;
    }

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

    public Map<String, Object> getPayload() {
        return payload;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public String getLastError() {
        return lastError;
    }

    public String getDlqReason() {
        return dlqReason;
    }

    // Setters
    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public void setDlq(boolean dlq) {
        this.dlq = dlq;
    }

    public void setDlqReason(String dlqReason) {
        this.dlqReason = dlqReason;
    }

    /**
     * Check if event has been processed
     */
    public boolean isProcessed() {
        return processedAt != null;
    }

    /**
     * Check if event is in dead letter queue
     */
    public boolean isDlq() {
        return dlq;
    }

    /**
     * Check if event can be retried
     */
    public boolean canRetry(int maxRetries) {
        return !dlq && (retryCount == null || retryCount < maxRetries);
    }

    /**
     * Increment retry count
     */
    public void incrementRetry() {
        this.retryCount = (this.retryCount == null ? 0 : this.retryCount) + 1;
    }

    /**
     * Mark as processed
     */
    public void markAsProcessed(Instant processedAt) {
        this.processedAt = processedAt;
    }

    /**
     * Mark as processed (now)
     */
    public void markAsProcessed() {
        markAsProcessed(Instant.now());
    }

    /**
     * Move to dead letter queue
     */
    public void moveToDlq(String reason) {
        this.dlq = true;
        this.dlqReason = reason;
    }

    /**
     * Mark as failed and move to DLQ
     */
    public void markAsFailed(String errorMessage) {
        this.lastError = errorMessage;
        moveToDlq("Max retries exceeded: " + errorMessage);
    }

    /**
     * Record processing error
     */
    public void recordError(String error) {
        this.lastError = error;
        incrementRetry();
    }

    /**
     * Builder for RawEvent
     */
    public static RawEventBuilder builder() {
        return new RawEventBuilder();
    }

    public static class RawEventBuilder {
        private Long id;
        private String eventId;
        private String eventType;
        private String workspaceId;
        private String taskId;
        private Instant occurredAt;
        private Map<String, Object> payload;
        private Instant receivedAt;
        private Instant processedAt;
        private Integer retryCount;
        private String lastError;
        private boolean dlq;
        private String dlqReason;

        RawEventBuilder() {
        }

        public RawEventBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public RawEventBuilder eventId(String eventId) {
            this.eventId = eventId;
            return this;
        }

        public RawEventBuilder eventType(String eventType) {
            this.eventType = eventType;
            return this;
        }

        public RawEventBuilder workspaceId(String workspaceId) {
            this.workspaceId = workspaceId;
            return this;
        }

        public RawEventBuilder taskId(String taskId) {
            this.taskId = taskId;
            return this;
        }

        public RawEventBuilder occurredAt(Instant occurredAt) {
            this.occurredAt = occurredAt;
            return this;
        }

        public RawEventBuilder payload(Map<String, Object> payload) {
            this.payload = payload;
            return this;
        }

        public RawEventBuilder receivedAt(Instant receivedAt) {
            this.receivedAt = receivedAt;
            return this;
        }

        public RawEventBuilder processedAt(Instant processedAt) {
            this.processedAt = processedAt;
            return this;
        }

        public RawEventBuilder retryCount(Integer retryCount) {
            this.retryCount = retryCount;
            return this;
        }

        public RawEventBuilder lastError(String lastError) {
            this.lastError = lastError;
            return this;
        }

        public RawEventBuilder dlq(boolean dlq) {
            this.dlq = dlq;
            return this;
        }

        public RawEventBuilder dlqReason(String dlqReason) {
            this.dlqReason = dlqReason;
            return this;
        }

        public RawEvent build() {
            RawEvent event = new RawEvent();
            event.id = this.id;
            event.eventId = this.eventId;
            event.eventType = this.eventType;
            event.workspaceId = this.workspaceId;
            event.taskId = this.taskId;
            event.occurredAt = this.occurredAt;
            event.payload = this.payload;
            event.receivedAt = this.receivedAt;
            event.processedAt = this.processedAt;
            event.retryCount = this.retryCount;
            event.lastError = this.lastError;
            event.dlq = this.dlq;
            event.dlqReason = this.dlqReason;
            return event;
        }
    }
}

