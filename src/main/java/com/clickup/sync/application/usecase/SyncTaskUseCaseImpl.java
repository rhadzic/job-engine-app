package com.clickup.sync.application.usecase;

import com.clickup.sync.application.port.in.SyncTaskUseCase;
import com.clickup.sync.application.port.out.RawEventRepository;
import com.clickup.sync.application.port.out.TaskProviderPort;
import com.clickup.sync.application.port.out.TaskRepositoryPort;
import com.clickup.sync.domain.model.RawEvent;
import com.clickup.sync.domain.model.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Use case implementation for syncing tasks from ClickUp to local database.
 * Handles:
 * - Fetching current task state from ClickUp API
 * - Upserting to tasks table
 * - Out-of-order event handling (occurred_at comparison)
 * - Marking events as processed
 */
@Service
public class SyncTaskUseCaseImpl implements SyncTaskUseCase {

    private static final Logger log = LoggerFactory.getLogger(SyncTaskUseCaseImpl.class);

    private final TaskProviderPort taskProvider;
    private final TaskRepositoryPort taskRepository;
    private final RawEventRepository rawEventRepository;

    public SyncTaskUseCaseImpl(
        TaskProviderPort taskProvider,
        TaskRepositoryPort taskRepository,
        RawEventRepository rawEventRepository
    ) {
        this.taskProvider = taskProvider;
        this.taskRepository = taskRepository;
        this.rawEventRepository = rawEventRepository;
    }

    @Override
    @Transactional
    public Task syncTask(String taskId, String eventId) {
        log.info("Syncing task: taskId={}, eventId={}", taskId, eventId);

        try {
            // 1. Fetch current state from ClickUp API
            Optional<Task> fetchedTask = taskProvider.fetchTask(taskId);

            if (fetchedTask.isEmpty()) {
                log.warn("Task not found or deleted in ClickUp: taskId={}", taskId);
                // Still mark event as processed - task doesn't exist anymore
                return null;
            }

            Task currentTask = fetchedTask.get();

            // 2. Check if we already have this task in DB
            Optional<Task> existingTask = taskRepository.findByClickupTaskId(taskId);

            if (existingTask.isPresent()) {
                Task existing = existingTask.get();

                // 3. Out-of-order check: only update if fetched task is newer
                if (currentTask.getUpdatedAt().isBefore(existing.getUpdatedAt())) {
                    log.info("Skipping older update: taskId={}, existing={}, fetched={}",
                        taskId, existing.getUpdatedAt(), currentTask.getUpdatedAt());
                    return existing; // Return existing without updating
                }

                // 4. Update existing task - preserve ID and VERSION for optimistic locking
                log.info("Updating existing task: taskId={}, version={}", taskId, existing.getVersion());
                currentTask.setId(existing.getId()); // Preserve DB ID
                currentTask.setVersion(existing.getVersion()); // Preserve version for optimistic locking
            }

            // 5. Save/Update task
            Task savedTask = taskRepository.save(currentTask);
            log.info("Task synced successfully: taskId={}, dbId={}, version={}",
                taskId, savedTask.getId(), savedTask.getVersion());

            return savedTask;

        } catch (TaskProviderPort.TaskProviderException e) {
            log.error("Failed to fetch task from ClickUp: taskId={}, retryable={}",
                taskId, e.isRetryable(), e);
            throw e; // Let worker handle retry logic
        }
    }

    @Override
    @Transactional
    public void markEventProcessed(String eventId) {
        log.debug("Marking event as processed: eventId={}", eventId);

        Optional<RawEvent> event = rawEventRepository.findByEventId(eventId);
        if (event.isEmpty()) {
            log.warn("Event not found for marking as processed: eventId={}", eventId);
            return;
        }

        RawEvent rawEvent = event.get();
        rawEvent.markAsProcessed();
        rawEventRepository.save(rawEvent);

        log.info("Event marked as processed: eventId={}", eventId);
    }

    @Override
    @Transactional
    public void markEventFailed(String eventId, String errorMessage) {
        log.warn("Marking event as failed: eventId={}, error={}", eventId, errorMessage);

        Optional<RawEvent> event = rawEventRepository.findByEventId(eventId);
        if (event.isEmpty()) {
            log.warn("Event not found for marking as failed: eventId={}", eventId);
            return;
        }

        RawEvent rawEvent = event.get();
        rawEvent.markAsFailed(errorMessage);
        rawEventRepository.save(rawEvent);

        log.error("Event marked as FAILED (DLQ): eventId={}, error={}", eventId, errorMessage);
    }
}

