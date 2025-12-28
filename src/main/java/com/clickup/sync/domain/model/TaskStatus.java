package com.clickup.sync.domain.model;

/**
 * Domain value object representing task status.
 */
public enum TaskStatus {
    INTAKE,
    REVIEW,
    IN_PROGRESS,
    BLOCKED,
    DONE,
    CANCELLED;

    public static TaskStatus fromString(String status) {
        if (status == null) {
            return null;
        }
        try {
            return TaskStatus.valueOf(status.toUpperCase().replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            // If status doesn't match enum, store as-is (this is flexible design)
            // In production, might want to log this or have UNKNOWN status
            return null;
        }
    }
}

