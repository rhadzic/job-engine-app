package com.clickup.sync.domain.model;

/**
 * Domain value object representing task priority.
 */
public enum TaskPriority {
    LOW,
    NORMAL,
    HIGH,
    URGENT;

    public static TaskPriority fromString(String priority) {
        if (priority == null) {
            return NORMAL;
        }
        try {
            return TaskPriority.valueOf(priority.toUpperCase());
        } catch (IllegalArgumentException e) {
            return NORMAL;
        }
    }
}

