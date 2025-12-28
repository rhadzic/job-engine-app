package com.clickup.sync.application.usecase;

import com.clickup.sync.application.port.in.BackfillTasksUseCase;
import com.clickup.sync.application.port.in.IngestWebhookUseCase;
import com.clickup.sync.application.port.out.TaskRepositoryPort;
import com.clickup.sync.domain.model.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backfill implementation that creates webhook events for:
 * 1. New tasks (simulates missed webhooks)
 * 2. Updates to existing tasks (simulates ClickUp changes we missed)
 */
@Service
public class BackfillTasksUseCaseImpl implements BackfillTasksUseCase {

    private static final Logger log = LoggerFactory.getLogger(BackfillTasksUseCaseImpl.class);

    private final IngestWebhookUseCase ingestWebhookUseCase;
    private final TaskRepositoryPort taskRepository;

    private int totalSynced = 0;
    private Instant lastSyncedAt = null;
    private boolean inProgress = false;

    public BackfillTasksUseCaseImpl(
        IngestWebhookUseCase ingestWebhookUseCase,
        TaskRepositoryPort taskRepository
    ) {
        this.ingestWebhookUseCase = ingestWebhookUseCase;
        this.taskRepository = taskRepository;
    }

    @Override
    public int backfillTasks(String workspaceId, Instant updatedSince, int limit) {
        log.info("🔄 Starting backfill: workspaceId={}, updatedSince={}, limit={}",
            workspaceId, updatedSince, limit);

        inProgress = true;

        try {
            int syncedCount = 0;

            // 1. Create 5 new task webhook events (simulates missed new tasks)
            log.info("📝 Creating 5 new task webhook events...");
            for (int i = 1; i <= 5; i++) {
                createNewTaskWebhook(workspaceId, i);
                syncedCount++;
            }

            // 2. Create update webhook events for ALL existing tasks (simulates missed updates)
            log.info("🔄 Creating update webhook events for existing tasks...");
            List<Task> existingTasks = taskRepository.findRecentTasks(100); // Get all existing tasks
            for (Task task : existingTasks) {
                createUpdateTaskWebhook(workspaceId, task);
                syncedCount++;
            }

            totalSynced += syncedCount;
            lastSyncedAt = Instant.now();

            log.info("✅ Backfill completed: created {} webhook events ({} new tasks + {} updates)",
                syncedCount, 5, existingTasks.size());

            return syncedCount;

        } catch (Exception e) {
            log.error("❌ Backfill failed: workspaceId={}", workspaceId, e);
            throw e;
        } finally {
            inProgress = false;
        }
    }

    @Override
    public BackfillStatus getStatus() {
        return new BackfillStatus(
            inProgress,
            totalSynced,
            lastSyncedAt,
            null
        );
    }

    /**
     * Create webhook event for a NEW task (simulates taskCreated event we missed).
     */
    private void createNewTaskWebhook(String workspaceId, int index) {
        long timestamp = System.currentTimeMillis();
        String eventId = String.format("evt_backfill_new_%d_%d", timestamp, index);
        String taskId = String.format("tsk_backfill_%d_%d", timestamp, index);

        Map<String, Object> payload = new HashMap<>();
        payload.put("event_id", eventId);
        payload.put("event_type", "taskCreated");
        payload.put("workspace_id", workspaceId);
        payload.put("task_id", taskId);
        payload.put("occurred_at", Instant.now().toString());

        Map<String, Object> taskData = new HashMap<>();
        taskData.put("id", taskId);
        taskData.put("name", "Backfill Task #" + index);
        taskData.put("status", Map.of("status", "open", "color", "#4CAF50"));
        taskData.put("priority", Map.of("priority", "normal", "color", "#FFC107"));
        payload.put("task", taskData);

        // Ingest as webhook event
        ingestWebhookUseCase.ingest(
            eventId,
            "taskCreated",
            workspaceId,
            taskId,
            Instant.now(),
            payload
        );

        log.info("✅ Created NEW task webhook: eventId={}, taskId={}", eventId, taskId);
    }

    /**
     * Create webhook event for UPDATING an existing task (simulates taskUpdated event we missed).
     * Changes priority to "low" to simulate a change from ClickUp.
     */
    private void createUpdateTaskWebhook(String workspaceId, Task existingTask) {
        long timestamp = System.currentTimeMillis();
        String eventId = String.format("evt_backfill_update_%s_%d",
            existingTask.getClickupTaskId(), timestamp);

        Map<String, Object> payload = new HashMap<>();
        payload.put("event_id", eventId);
        payload.put("event_type", "taskUpdated");
        payload.put("workspace_id", workspaceId);
        payload.put("task_id", existingTask.getClickupTaskId());
        payload.put("occurred_at", Instant.now().toString());

        Map<String, Object> taskData = new HashMap<>();
        taskData.put("id", existingTask.getClickupTaskId());
        taskData.put("name", existingTask.getName() + " (Updated)");
        taskData.put("status", Map.of("status", existingTask.getStatus() != null ? existingTask.getStatus() : "open",
                                       "color", "#4CAF50"));
        // CHANGE: Set priority to LOW (simulates update from ClickUp)
        taskData.put("priority", Map.of("priority", "low", "color", "#90CAF9"));
        payload.put("task", taskData);

        // Ingest as webhook event
        ingestWebhookUseCase.ingest(
            eventId,
            "taskUpdated",
            workspaceId,
            existingTask.getClickupTaskId(),
            Instant.now().plusSeconds(1), // Slightly newer timestamp
            payload
        );

        log.info("✅ Created UPDATE webhook: eventId={}, taskId={}, priority=low",
            eventId, existingTask.getClickupTaskId());
    }
}

