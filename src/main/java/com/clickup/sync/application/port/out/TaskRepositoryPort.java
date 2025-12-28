package com.clickup.sync.application.port.out;

import com.clickup.sync.domain.model.Task;

import java.util.List;
import java.util.Optional;

/**
 * Repository port for Task entity persistence.
 * Follows hexagonal architecture - domain layer defines the contract.
 */
public interface TaskRepositoryPort {

    /**
     * Save or update a task.
     *
     * @param task Task to save
     * @return Saved task with updated timestamps
     */
    Task save(Task task);

    /**
     * Find task by ClickUp task ID.
     *
     * @param clickupTaskId ClickUp task ID
     * @return Task if found
     */
    Optional<Task> findByClickupTaskId(String clickupTaskId);

    /**
     * Check if task exists.
     *
     * @param clickupTaskId ClickUp task ID
     * @return true if exists
     */
    boolean existsByClickupTaskId(String clickupTaskId);

    /**
     * Find recent tasks ordered by updated timestamp.
     *
     * @param limit Maximum number of tasks to return
     * @return List of recent tasks
     */
    List<Task> findRecentTasks(int limit);
}

