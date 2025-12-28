package com.clickup.sync.adapter.in.worker;

import com.clickup.sync.application.port.in.SyncTaskUseCase;
import com.clickup.sync.application.port.out.RawEventRepository;
import com.clickup.sync.application.port.out.TaskProviderPort;
import com.clickup.sync.domain.model.RawEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Background worker that processes unprocessed webhook events.
 *
 * Responsibilities:
 * - Poll for unprocessed events from raw_events table
 * - Fetch current task state from ClickUp API
 * - Upsert to tasks table
 * - Mark events as processed or failed (DLQ)
 * - Handle retries and rate limits
 */
@Component
public class EventProcessingWorker {

    private static final Logger log = LoggerFactory.getLogger(EventProcessingWorker.class);

    private final RawEventRepository rawEventRepository;
    private final SyncTaskUseCase syncTaskUseCase;

    @Value("${worker.event-processing.batch-size:10}")
    private int batchSize;

    @Value("${worker.event-processing.max-retries:3}")
    private int maxRetries;

    public EventProcessingWorker(
        RawEventRepository rawEventRepository,
        SyncTaskUseCase syncTaskUseCase
    ) {
        this.rawEventRepository = rawEventRepository;
        this.syncTaskUseCase = syncTaskUseCase;
    }

    /**
     * Process pending events periodically.
     * Runs every 5 seconds (configurable).
     */
    @Scheduled(fixedDelayString = "${worker.event-processing.fixed-delay:5000}")
    public void processPendingEvents() {
        try {
            // 1. Fetch unprocessed events (batch)
            List<RawEvent> pendingEvents = rawEventRepository.findUnprocessedEvents(batchSize);

            if (pendingEvents.isEmpty()) {
                log.debug("No pending events to process");
                return;
            }

            log.info("🔄 Processing {} pending events", pendingEvents.size());

            // 2. Process each event
            for (RawEvent event : pendingEvents) {
                processEvent(event);
            }

            log.info("✅ Completed processing batch of {} events", pendingEvents.size());

        } catch (Exception e) {
            log.error("❌ Error in event processing worker", e);
        }
    }

    /**
     * Process a single event.
     */
    @SuppressWarnings("unchecked")
    private void processEvent(RawEvent event) {
        String eventId = event.getEventId();
        String taskId = event.getTaskId();

        log.info("Processing event: eventId={}, taskId={}, attempt={}",
            eventId, taskId, event.getRetryCount());

        try {
            // 1. Check if event can be retried
            if (!event.canRetry(maxRetries)) {
                log.warn("Event exceeded max retries, moving to DLQ: eventId={}", eventId);
                syncTaskUseCase.markEventFailed(eventId, "Max retries exceeded");
                return;
            }

            // 2. Extract task data from webhook payload and set it for MockTaskProvider
            java.util.Map<String, Object> payload = event.getPayload();
            java.util.Map<String, Object> taskData = (java.util.Map<String, Object>) payload.get("task");

            if (taskData != null) {
                com.clickup.sync.adapter.out.clickup.MockTaskProviderAdapter.setCustomTaskData(taskData);
                log.debug("Set custom task data from webhook payload for taskId={}", taskId);
            }

            try {
                // DEMO: Simulate failure for tasks ending with "7" to demonstrate retry + DLQ
                if (taskId != null && taskId.endsWith("7")) {
                    int retryCount = event.getRetryCount();
                    log.warn("🎭 DEMO: Simulating failure for taskId ending with '7': taskId={}, attempt={}",
                        taskId, retryCount);

                    throw new RuntimeException(
                        String.format("DEMO: Simulated processing failure for task ending with '7' (attempt %d/%d)",
                            retryCount + 1, maxRetries)
                    );
                }

                // 3. Sync task (will use custom data if set)
                syncTaskUseCase.syncTask(taskId, eventId);

                // 4. Mark as processed
                syncTaskUseCase.markEventProcessed(eventId);

                log.info("✅ Event processed successfully: eventId={}, taskId={}", eventId, taskId);
            } finally {
                // Always clear custom data
                com.clickup.sync.adapter.out.clickup.MockTaskProviderAdapter.clearCustomTaskData();
            }

        } catch (TaskProviderPort.TaskProviderException e) {
            handleProviderException(event, e);

        } catch (Exception e) {
            handleGenericException(event, e);
        }
    }

    /**
     * Handle ClickUp API exceptions (rate limits, network errors, etc.)
     */
    private void handleProviderException(RawEvent event, TaskProviderPort.TaskProviderException e) {
        String eventId = event.getEventId();

        log.warn("ClickUp API error for event: eventId={}, retryable={}, retryAfter={}",
            eventId, e.isRetryable(), e.getRetryAfterSeconds(), e);

        if (e.isRetryable()) {
            // Increment retry count
            event.incrementRetry();
            event.setLastError(e.getMessage());
            rawEventRepository.save(event);

            log.info("Event will be retried: eventId={}, retryCount={}",
                eventId, event.getRetryCount());

            // If rate limited, log wait time
            if (e.getRetryAfterSeconds() != null) {
                log.info("Rate limited - retry after {} seconds", e.getRetryAfterSeconds());
            }

        } else {
            // Non-retryable error - move to DLQ
            syncTaskUseCase.markEventFailed(eventId, e.getMessage());
            log.error("Non-retryable error, moved to DLQ: eventId={}", eventId);
        }
    }

    /**
     * Handle unexpected exceptions
     */
    private void handleGenericException(RawEvent event, Exception e) {
        String eventId = event.getEventId();

        log.error("Unexpected error processing event: eventId={}", eventId, e);

        // Increment retry count
        event.incrementRetry();
        event.setLastError(e.getMessage());
        rawEventRepository.save(event);

        log.info("Event will be retried: eventId={}, retryCount={}",
            eventId, event.getRetryCount());
    }
}

