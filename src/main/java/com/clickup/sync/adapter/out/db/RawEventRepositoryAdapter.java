package com.clickup.sync.adapter.out.db;

import com.clickup.sync.adapter.out.db.entity.RawEventEntity;
import com.clickup.sync.application.port.out.RawEventRepository;
import com.clickup.sync.domain.model.RawEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Adapter implementation of RawEventRepository port.
 * Maps between domain model (RawEvent) and persistence model (RawEventEntity).
 */
@Component
public class RawEventRepositoryAdapter implements RawEventRepository {

    private final RawEventJpaRepository jpaRepository;

    public RawEventRepositoryAdapter(RawEventJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public RawEvent save(RawEvent event) {
        RawEventEntity entity = toEntity(event);
        RawEventEntity savedEntity = jpaRepository.save(entity);
        return toDomain(savedEntity);
    }

    @Override
    public Optional<RawEvent> findByEventId(String eventId) {
        return jpaRepository.findByEventId(eventId)
            .map(this::toDomain);
    }

    @Override
    public boolean existsByEventId(String eventId) {
        return jpaRepository.existsByEventId(eventId);
    }

    @Override
    @Transactional
    public List<RawEvent> findUnprocessedEvents(int limit) {
        return jpaRepository.findUnprocessedEventsForUpdate(limit)
            .stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    public List<RawEvent> findRecentEvents(int limit) {
        return jpaRepository.findRecentEvents(limit)
            .stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    // Mapping methods

    private RawEventEntity toEntity(RawEvent domain) {
        RawEventEntity entity = new RawEventEntity();
        entity.setId(domain.getId());
        entity.setEventId(domain.getEventId());
        entity.setEventType(domain.getEventType());
        entity.setWorkspaceId(domain.getWorkspaceId());
        entity.setTaskId(domain.getTaskId());
        entity.setOccurredAt(domain.getOccurredAt());
        entity.setPayload(domain.getPayload());
        entity.setReceivedAt(domain.getReceivedAt());
        entity.setProcessedAt(domain.getProcessedAt());
        entity.setRetryCount(domain.getRetryCount());
        entity.setLastError(domain.getLastError());
        entity.setIsDlq(domain.isDlq());
        entity.setDlqReason(domain.getDlqReason());
        return entity;
    }

    private RawEvent toDomain(RawEventEntity entity) {
        return RawEvent.builder()
            .id(entity.getId())
            .eventId(entity.getEventId())
            .eventType(entity.getEventType())
            .workspaceId(entity.getWorkspaceId())
            .taskId(entity.getTaskId())
            .occurredAt(entity.getOccurredAt())
            .payload(entity.getPayload())
            .receivedAt(entity.getReceivedAt())
            .processedAt(entity.getProcessedAt())
            .retryCount(entity.getRetryCount())
            .lastError(entity.getLastError())
            .dlq(entity.getIsDlq())
            .dlqReason(entity.getDlqReason())
            .build();
    }
}

