package com.clickup.sync.adapter.out.db;

import com.clickup.sync.adapter.out.db.entity.RawEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for RawEventEntity.
 */
@Repository
public interface RawEventJpaRepository extends JpaRepository<RawEventEntity, Long> {

    /**
     * Find event by ClickUp event_id.
     */
    Optional<RawEventEntity> findByEventId(String eventId);

    /**
     * Check if event with given event_id exists.
     */
    boolean existsByEventId(String eventId);

    /**
     * Find unprocessed events for worker.
     * Uses FOR UPDATE SKIP LOCKED to prevent concurrent processing.
     */
    @Query(value = """
        SELECT * FROM raw_events 
        WHERE processed_at IS NULL 
        AND is_dlq = false 
        ORDER BY occurred_at ASC 
        LIMIT :limit
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<RawEventEntity> findUnprocessedEventsForUpdate(@Param("limit") int limit);

    /**
     * Find recent events for dashboard (all events, newest first).
     */
    @Query(value = """
        SELECT * FROM raw_events 
        ORDER BY received_at DESC 
        LIMIT :limit
        """, nativeQuery = true)
    List<RawEventEntity> findRecentEvents(@Param("limit") int limit);
}

