package com.clickup.sync.adapter.out.clickup;

import com.clickup.sync.application.port.out.TaskProviderPort;
import com.clickup.sync.domain.model.Assignee;
import com.clickup.sync.domain.model.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Mock implementation of TaskProviderPort for development and testing.
 * Can use custom data from webhook payload or return hardcoded mock data.
 *
 * Enable with: clickup.api.mock=true (default in dev)
 */
@Component
@ConditionalOnProperty(name = "clickup.api.mock", havingValue = "true", matchIfMissing = true)
public class MockTaskProviderAdapter implements TaskProviderPort {

    private static final Logger log = LoggerFactory.getLogger(MockTaskProviderAdapter.class);

    // Thread-local storage for custom task data (set by event processor)
    private static final ThreadLocal<Map<String, Object>> CUSTOM_TASK_DATA = new ThreadLocal<>();

    /**
     * Set custom task data that will be returned by fetchTask.
     * Used by event processor to inject webhook payload data.
     */
    public static void setCustomTaskData(Map<String, Object> taskData) {
        CUSTOM_TASK_DATA.set(taskData);
    }

    /**
     * Clear custom task data after use.
     */
    public static void clearCustomTaskData() {
        CUSTOM_TASK_DATA.remove();
    }

    @Override
    public Optional<Task> fetchTask(String taskId) {
        log.info("🔧 MOCK: Fetching task from ClickUp API: taskId={}", taskId);

        // Simulate API delay
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Mock task data based on task ID pattern
        if (taskId.startsWith("tsk_deleted_")) {
            log.info("🔧 MOCK: Task is deleted: taskId={}", taskId);
            return Optional.empty();
        }

        // Check if custom task data is provided (from webhook payload)
        Map<String, Object> customData = CUSTOM_TASK_DATA.get();
        if (customData != null) {
            log.info("🔧 MOCK: Using custom task data from webhook payload");
            Task task = buildTaskFromPayload(taskId, customData);
            return Optional.of(task);
        }

        // Default mock task data
        Task mockTask = Task.builder()
            .clickupTaskId(taskId)
            .workspaceId("wk_123")
            .name("Mock Task: " + taskId)
            .description("This is a mock task returned by MockTaskProviderAdapter for development")
            .status("in progress")
            .statusColor("#2196F3")
            .priority("high")
            .priorityColor("#FF5722")
            .assignees(List.of(
                Assignee.builder()
                    .userId("usr_42")
                    .username("john.doe")
                    .email("john.doe@example.com")
                    .build()
            ))
            .createdAt(Instant.now().minusSeconds(86400)) // 1 day ago
            .updatedAt(Instant.now())
            .version(1L)
            .deleted(false)
            .build();

        log.info("🔧 MOCK: Returning mock task: taskId={}, name={}", taskId, mockTask.getName());
        return Optional.of(mockTask);
    }

    /**
     * Build Task from webhook payload data.
     */
    @SuppressWarnings("unchecked")
    private Task buildTaskFromPayload(String taskId, Map<String, Object> payloadTaskData) {
        String name = (String) payloadTaskData.getOrDefault("name", "Mock Task: " + taskId);

        // Extract status
        Map<String, Object> statusMap = (Map<String, Object>) payloadTaskData.get("status");
        String status = statusMap != null ? (String) statusMap.get("status") : "open";
        String statusColor = statusMap != null ? (String) statusMap.get("color") : "#4CAF50";

        // Extract priority
        Map<String, Object> priorityMap = (Map<String, Object>) payloadTaskData.get("priority");
        String priority = priorityMap != null ? (String) priorityMap.get("priority") : "normal";
        String priorityColor = priorityMap != null ? (String) priorityMap.get("color") : "#FFC107";

        log.info("🔧 MOCK: Building task from payload: taskId={}, name={}, priority={}",
            taskId, name, priority);

        return Task.builder()
            .clickupTaskId(taskId)
            .workspaceId("wk_123")
            .name(name)
            .description("Task from webhook payload")
            .status(status)
            .statusColor(statusColor)
            .priority(priority)
            .priorityColor(priorityColor)
            .assignees(List.of())
            .createdAt(Instant.now().minusSeconds(86400))
            .updatedAt(Instant.now())
            .version(1L)
            .deleted(false)
            .build();
    }
}
