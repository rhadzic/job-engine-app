package com.clickup.sync.adapter.in.web;

import com.clickup.sync.application.port.out.RawEventRepository;
import com.clickup.sync.application.port.out.TaskRepositoryPort;
import com.clickup.sync.domain.model.RawEvent;
import com.clickup.sync.domain.model.Task;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST controller for dashboard data API.
 * Provides data for UI to display events and tasks.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*") // Allow CORS for local development
public class DashboardApiController {

    private final RawEventRepository rawEventRepository;
    private final TaskRepositoryPort taskRepository;

    public DashboardApiController(
        RawEventRepository rawEventRepository,
        TaskRepositoryPort taskRepository
    ) {
        this.rawEventRepository = rawEventRepository;
        this.taskRepository = taskRepository;
    }

    /**
     * Get recent events for dashboard display.
     *
     * GET /api/events?limit=10
     */
    @GetMapping("/events")
    public List<Map<String, Object>> getRecentEvents(
        @RequestParam(defaultValue = "10") int limit
    ) {
        // Get ALL recent events (both processed and unprocessed)
        List<RawEvent> events = rawEventRepository.findRecentEvents(limit);

        return events.stream()
            .map(this::eventToMap)
            .collect(Collectors.toList());
    }

    /**
     * Get recent tasks for dashboard display.
     *
     * GET /api/tasks?limit=10
     */
    @GetMapping("/tasks")
    public List<Map<String, Object>> getRecentTasks(
        @RequestParam(defaultValue = "10") int limit
    ) {
        // Get real tasks from database
        List<Task> tasks = taskRepository.findRecentTasks(limit);

        return tasks.stream()
            .map(this::taskToMap)
            .collect(Collectors.toList());
    }

    /**
     * Get dashboard summary statistics.
     *
     * GET /api/summary
     */
    @GetMapping("/summary")
    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new HashMap<>();

        try {
            int pendingCount = rawEventRepository.findUnprocessedEvents(1000).size();

            summary.put("status", "operational");
            summary.put("pendingEvents", pendingCount);
            summary.put("message", "System is running");

            // Add more stats as needed
            summary.put("totalEventsToday", "N/A - add query");
            summary.put("totalTasksSynced", "N/A - add query");

        } catch (Exception e) {
            summary.put("status", "error");
            summary.put("error", e.getMessage());
        }

        return summary;
    }

    /**
     * Convert RawEvent to Map for JSON serialization.
     */
    private Map<String, Object> eventToMap(RawEvent event) {
        Map<String, Object> map = new HashMap<>();
        map.put("eventId", event.getEventId());
        map.put("eventType", event.getEventType());
        map.put("taskId", event.getTaskId());
        map.put("workspaceId", event.getWorkspaceId());

        // Determine status: DLQ > PROCESSED > PENDING
        String status;
        if (event.isDlq()) {
            status = "DLQ";  // Dead Letter Queue (failed after retries)
        } else if (event.isProcessed()) {
            status = "PROCESSED";
        } else {
            status = "PENDING";
        }
        map.put("status", status);

        map.put("receivedAt", event.getReceivedAt().toString());
        map.put("processedAt", event.getProcessedAt() != null ? event.getProcessedAt().toString() : null);
        map.put("retryCount", event.getRetryCount());
        map.put("isDlq", event.isDlq());
        return map;
    }

    /**
     * Convert Task to Map for JSON serialization.
     */
    private Map<String, Object> taskToMap(Task task) {
        Map<String, Object> map = new HashMap<>();
        map.put("clickupTaskId", task.getClickupTaskId());
        map.put("name", task.getName());
        map.put("status", task.getStatus());
        map.put("priority", task.getPriority());
        map.put("updatedAt", task.getUpdatedAt() != null ? task.getUpdatedAt().toString() : null);
        map.put("createdAt", task.getCreatedAt() != null ? task.getCreatedAt().toString() : null);
        map.put("workspaceId", task.getWorkspaceId());
        return map;
    }
}

