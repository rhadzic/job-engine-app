package com.clickup.sync.adapter.out.db;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA repository for Task entity.
 */
@Repository
public interface TaskJpaRepository extends JpaRepository<TaskEntity, Long> {

    /**
     * Find task by ClickUp task ID.
     */
    Optional<TaskEntity> findByClickupTaskId(String clickupTaskId);

    /**
     * Check if task exists by ClickUp task ID.
     */
    boolean existsByClickupTaskId(String clickupTaskId);

    /**
     * Find recent tasks ordered by updated timestamp.
     */
    @Query(value = """
        SELECT * FROM tasks 
        WHERE is_deleted = false 
        ORDER BY updated_at DESC 
        LIMIT :limit
        """, nativeQuery = true)
    List<TaskEntity> findRecentTasks(@Param("limit") int limit);
}

