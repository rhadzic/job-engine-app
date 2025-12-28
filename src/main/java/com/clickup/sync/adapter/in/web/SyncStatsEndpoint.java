package com.clickup.sync.adapter.in.web;

import com.clickup.sync.application.port.out.RawEventRepository;
import com.clickup.sync.application.port.out.TaskRepositoryPort;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Custom Actuator endpoint for sync statistics.
 * Accessible at: /actuator/sync-stats
 */
@Component
@Endpoint(id = "sync-stats")
public class SyncStatsEndpoint {

    private final RawEventRepository rawEventRepository;
    private final TaskRepositoryPort taskRepository;

    public SyncStatsEndpoint(
        RawEventRepository rawEventRepository,
        TaskRepositoryPort taskRepository
    ) {
        this.rawEventRepository = rawEventRepository;
        this.taskRepository = taskRepository;
    }

    @ReadOperation
    public Map<String, Object> syncStats() {
        Map<String, Object> stats = new HashMap<>();

        try {
            // Count pending events
            int pendingCount = rawEventRepository.findUnprocessedEvents(1000).size();

            // In production, you'd have additional queries:
            // - Total events count
            // - Processed events count
            // - Failed/DLQ count
            // - Tasks synced count
            // - Last sync timestamp

            stats.put("status", "operational");
            stats.put("pendingEvents", pendingCount);
            stats.put("message", "Sync statistics");

            // Mock additional stats
            stats.put("totalEventsReceived", "N/A - add query");
            stats.put("totalEventsProcessed", "N/A - add query");
            stats.put("totalEventsFailed", "N/A - add query");
            stats.put("totalTasksSynced", "N/A - add query");

        } catch (Exception e) {
            stats.put("status", "error");
            stats.put("error", e.getMessage());
        }

        return stats;
    }
}

