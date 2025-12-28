package com.clickup.sync.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Domain entity representing a ClickUp Task.
 * This is the core business object isolated from persistence concerns.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Task {

    private Long id;
    private String clickupTaskId;  // ClickUp's task ID
    private String workspaceId;

    private String name;  // Task title/name
    private String description;

    // Status - simple strings for flexibility
    private String status;
    private String statusColor;

    // Priority - simple strings for flexibility
    private String priority;
    private String priorityColor;

    private List<Assignee> assignees;
    private List<String> tags;
    private Map<String, Object> customFields;

    private Instant createdAt;      // When task was created in ClickUp
    private Instant updatedAt;      // When task was last updated in ClickUp

    private boolean deleted;
    private Instant deletedAt;

    private Long version;  // For optimistic locking

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String clickupTaskId;
        private String workspaceId;
        private String name;
        private String description;
        private String status;
        private String statusColor;
        private String priority;
        private String priorityColor;
        private List<Assignee> assignees;
        private List<String> tags;
        private Map<String, Object> customFields;
        private Instant createdAt;
        private Instant updatedAt;
        private boolean deleted;
        private Instant deletedAt;
        private Long version;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder clickupTaskId(String clickupTaskId) {
            this.clickupTaskId = clickupTaskId;
            return this;
        }

        public Builder workspaceId(String workspaceId) {
            this.workspaceId = workspaceId;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder statusColor(String statusColor) {
            this.statusColor = statusColor;
            return this;
        }

        public Builder priority(String priority) {
            this.priority = priority;
            return this;
        }

        public Builder priorityColor(String priorityColor) {
            this.priorityColor = priorityColor;
            return this;
        }

        public Builder assignees(List<Assignee> assignees) {
            this.assignees = assignees;
            return this;
        }

        public Builder tags(List<String> tags) {
            this.tags = tags;
            return this;
        }

        public Builder customFields(Map<String, Object> customFields) {
            this.customFields = customFields;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Builder deleted(boolean deleted) {
            this.deleted = deleted;
            return this;
        }

        public Builder deletedAt(Instant deletedAt) {
            this.deletedAt = deletedAt;
            return this;
        }

        public Builder version(Long version) {
            this.version = version;
            return this;
        }

        public Task build() {
            Task task = new Task();
            task.id = this.id;
            task.clickupTaskId = this.clickupTaskId;
            task.workspaceId = this.workspaceId;
            task.name = this.name;
            task.description = this.description;
            task.status = this.status;
            task.statusColor = this.statusColor;
            task.priority = this.priority;
            task.priorityColor = this.priorityColor;
            task.assignees = this.assignees;
            task.tags = this.tags;
            task.customFields = this.customFields;
            task.createdAt = this.createdAt;
            task.updatedAt = this.updatedAt;
            task.deleted = this.deleted;
            task.deletedAt = this.deletedAt;
            task.version = this.version;
            return task;
        }
    }

    /**
     * Domain validation: Check if this task can be updated by an event.
     * Implements out-of-order event handling logic.
     *
     * @param eventUpdatedAt Timestamp when the task was updated in ClickUp
     * @return true if the event is newer or equal to current task state
     */
    public boolean canBeUpdatedBy(Instant eventUpdatedAt) {
        if (updatedAt == null) {
            return true;
        }
        // Only accept updates that are newer or equal
        return !eventUpdatedAt.isBefore(updatedAt);
    }

    /**
     * Mark task as deleted (soft delete)
     */
    public void markAsDeleted(Instant deletedAt) {
        this.deleted = true;
        this.deletedAt = deletedAt;
        this.updatedAt = deletedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getClickupTaskId() {
        return clickupTaskId;
    }

    public void setClickupTaskId(String clickupTaskId) {
        this.clickupTaskId = clickupTaskId;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(String workspaceId) {
        this.workspaceId = workspaceId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusColor() {
        return statusColor;
    }

    public void setStatusColor(String statusColor) {
        this.statusColor = statusColor;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getPriorityColor() {
        return priorityColor;
    }

    public void setPriorityColor(String priorityColor) {
        this.priorityColor = priorityColor;
    }

    public List<Assignee> getAssignees() {
        return assignees;
    }

    public void setAssignees(List<Assignee> assignees) {
        this.assignees = assignees;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public Map<String, Object> getCustomFields() {
        return customFields;
    }

    public void setCustomFields(Map<String, Object> customFields) {
        this.customFields = customFields;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
