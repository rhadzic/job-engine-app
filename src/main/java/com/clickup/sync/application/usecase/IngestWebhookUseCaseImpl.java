package com.clickup.sync.application.usecase;

import com.clickup.sync.application.port.in.IngestWebhookUseCase;
import com.clickup.sync.application.port.out.RawEventRepository;
import com.clickup.sync.domain.model.RawEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

/**
 * Use case implementation for ingesting webhook events.
 * Handles idempotency and persistence.
 */
@Service
@Transactional
public class IngestWebhookUseCaseImpl implements IngestWebhookUseCase {

    private static final Logger log = LoggerFactory.getLogger(IngestWebhookUseCaseImpl.class);

    private final RawEventRepository rawEventRepository;

    public IngestWebhookUseCaseImpl(RawEventRepository rawEventRepository) {
        this.rawEventRepository = rawEventRepository;
    }

    @Override
    public RawEvent ingest(
        String eventId,
        String eventType,
        String workspaceId,
        String taskId,
        Instant occurredAt,
        Map<String, Object> payload
    ) {
        log.debug("Ingesting webhook event: eventId={}, eventType={}, taskId={}",
            eventId, eventType, taskId);

        // Check for duplicate (idempotency)
        if (rawEventRepository.existsByEventId(eventId)) {
            log.info("Duplicate event received (idempotency): eventId={}", eventId);
            return rawEventRepository.findByEventId(eventId)
                .orElseThrow(() -> new IllegalStateException("Event exists but not found: " + eventId));
        }

        // Create new raw event
        RawEvent event = RawEvent.builder()
            .eventId(eventId)
            .eventType(eventType)
            .workspaceId(workspaceId)
            .taskId(taskId)
            .occurredAt(occurredAt)
            .payload(payload)
            .receivedAt(Instant.now())
            .retryCount(0)
            .dlq(false)
            .build();

        // Save to database
        RawEvent savedEvent = rawEventRepository.save(event);

        log.info("Webhook event ingested successfully: eventId={}, id={}",
            savedEvent.getEventId(), savedEvent.getId());

        return savedEvent;
    }

    @Override
    public boolean isDuplicate(String eventId) {
        return rawEventRepository.existsByEventId(eventId);
    }
}

