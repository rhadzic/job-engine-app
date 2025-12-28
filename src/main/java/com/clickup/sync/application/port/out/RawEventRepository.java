package com.clickup.sync.application.port.out;

import com.clickup.sync.domain.model.RawEvent;

import java.util.List;
import java.util.Optional;

/**
 * Output port for RawEvent persistence.
 * This defines what the domain needs from persistence layer.
 */
public interface RawEventRepository {

    /**
     * Save or update a raw event.
     * Implements upsert logic using event_id unique constraint.
     *
     * @param event The event to save
     * @return The saved event with generated ID
     */
    RawEvent save(RawEvent event);

    /**
     * Find event by ClickUp event_id.
     * Used for idempotency checks.
     *
     * @param eventId The ClickUp event identifier
     * @return Optional containing the event if found
     */
    Optional<RawEvent> findByEventId(String eventId);

    /**
     * Check if event with given event_id already exists.
     *
     * @param eventId The ClickUp event identifier
     * @return true if event exists
     */
    boolean existsByEventId(String eventId);

    /**
     * Find unprocessed events for worker processing.
     * Returns events where processed_at IS NULL and dlq = false,
     * ordered by occurred_at ASC (process oldest first).
     *
     * @param limit Maximum number of events to return
     * @return List of unprocessed events
     */
    List<RawEvent> findUnprocessedEvents(int limit);

    /**
     * Find recent events for dashboard display (all events).
     * Returns all events ordered by received_at DESC.
     *
     * @param limit Maximum number of events to return
     * @return List of recent events
     */
    List<RawEvent> findRecentEvents(int limit);
}

