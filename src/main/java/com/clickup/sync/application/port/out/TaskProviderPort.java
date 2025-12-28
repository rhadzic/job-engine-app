package com.clickup.sync.application.port.out;

import com.clickup.sync.domain.model.Task;

import java.util.Optional;

/**
 * Port for external ClickUp API integration.
 * Abstracts the external API to enable testing and mocking.
 */
public interface TaskProviderPort {

    /**
     * Fetch task details from ClickUp API.
     *
     * @param taskId ClickUp task ID
     * @return Task details, or empty if not found/deleted
     * @throws TaskProviderException if API call fails (network, rate limit, etc.)
     */
    Optional<Task> fetchTask(String taskId) throws TaskProviderException;

    /**
     * Exception thrown when ClickUp API call fails.
     */
    class TaskProviderException extends RuntimeException {
        private final boolean retryable;
        private final Integer retryAfterSeconds;

        public TaskProviderException(String message, boolean retryable) {
            super(message);
            this.retryable = retryable;
            this.retryAfterSeconds = null;
        }

        public TaskProviderException(String message, boolean retryable, Integer retryAfterSeconds) {
            super(message);
            this.retryable = retryable;
            this.retryAfterSeconds = retryAfterSeconds;
        }

        public boolean isRetryable() {
            return retryable;
        }

        public Integer getRetryAfterSeconds() {
            return retryAfterSeconds;
        }
    }
}

