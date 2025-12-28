package com.clickup.sync.adapter.out.db;

import com.clickup.sync.application.port.out.TaskRepositoryPort;
import com.clickup.sync.domain.model.Assignee;
import com.clickup.sync.domain.model.Task;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Adapter that implements TaskRepositoryPort using JPA.
 * Handles mapping between domain Task and JPA TaskEntity.
 */
@Component
public class TaskRepositoryAdapter implements TaskRepositoryPort {

    private static final Logger log = LoggerFactory.getLogger(TaskRepositoryAdapter.class);

    private final TaskJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    public TaskRepositoryAdapter(TaskJpaRepository jpaRepository, ObjectMapper objectMapper) {
        this.jpaRepository = jpaRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public Task save(Task task) {
        TaskEntity entity = toEntity(task);
        TaskEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Task> findByClickupTaskId(String clickupTaskId) {
        return jpaRepository.findByClickupTaskId(clickupTaskId)
            .map(this::toDomain);
    }

    @Override
    public boolean existsByClickupTaskId(String clickupTaskId) {
        return jpaRepository.existsByClickupTaskId(clickupTaskId);
    }

    @Override
    public List<Task> findRecentTasks(int limit) {
        return jpaRepository.findRecentTasks(limit)
            .stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    /**
     * Map domain Task to JPA TaskEntity
     */
    private TaskEntity toEntity(Task task) {
        try {
            TaskEntity entity = new TaskEntity();
            entity.setId(task.getId());
            entity.setClickupTaskId(task.getClickupTaskId());
            entity.setWorkspaceId(task.getWorkspaceId());
            entity.setName(task.getName());
            entity.setDescription(task.getDescription());
            entity.setStatus(task.getStatus());
            entity.setStatusColor(task.getStatusColor());
            entity.setPriority(task.getPriority());
            entity.setPriorityColor(task.getPriorityColor());
            entity.setAssignees(task.getAssignees() != null ? objectMapper.writeValueAsString(task.getAssignees()) : null);
            entity.setTags(task.getTags() != null ? objectMapper.writeValueAsString(task.getTags()) : null);
            entity.setCustomFields(task.getCustomFields() != null ? objectMapper.writeValueAsString(task.getCustomFields()) : null);
            entity.setClickupCreatedAt(task.getCreatedAt());
            entity.setClickupUpdatedAt(task.getUpdatedAt());
            entity.setDeleted(task.isDeleted());
            entity.setVersion(task.getVersion());
            return entity;
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize task to entity: taskId={}", task.getClickupTaskId(), e);
            throw new RuntimeException("Failed to serialize task", e);
        }
    }

    /**
     * Map JPA TaskEntity to domain Task
     */
    private Task toDomain(TaskEntity entity) {
        try {
            return Task.builder()
                .id(entity.getId())
                .clickupTaskId(entity.getClickupTaskId())
                .workspaceId(entity.getWorkspaceId())
                .name(entity.getName())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .statusColor(entity.getStatusColor())
                .priority(entity.getPriority())
                .priorityColor(entity.getPriorityColor())
                .assignees(entity.getAssignees() != null ?
                    objectMapper.readValue(entity.getAssignees(), new TypeReference<List<Assignee>>() {}) : null)
                .tags(entity.getTags() != null ?
                    objectMapper.readValue(entity.getTags(), new TypeReference<List<String>>() {}) : null)
                .customFields(entity.getCustomFields() != null ?
                    objectMapper.readValue(entity.getCustomFields(), new TypeReference<Map<String, Object>>() {}) : null)
                .createdAt(entity.getClickupCreatedAt())
                .updatedAt(entity.getClickupUpdatedAt())
                .deleted(entity.isDeleted())
                .version(entity.getVersion())
                .build();
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize entity to task: taskId={}", entity.getClickupTaskId(), e);
            throw new RuntimeException("Failed to deserialize task", e);
        }
    }
}

