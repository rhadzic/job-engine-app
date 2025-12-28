package com.clickup.sync.adapter.in.web;

import com.clickup.sync.adapter.in.web.security.RateLimiter;
import com.clickup.sync.application.port.out.RawEventRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator for worker processing status.
 * Shows if events are being processed and system is healthy.
 */
@Component
public class WorkerHealthIndicator implements HealthIndicator {

    private final RawEventRepository rawEventRepository;

    public WorkerHealthIndicator(RawEventRepository rawEventRepository) {
        this.rawEventRepository = rawEventRepository;
    }

    @Override
    public Health health() {
        try {
            // Check for pending events
            int pendingCount = rawEventRepository.findUnprocessedEvents(1).size();

            // Check for stuck events (pending > 5 minutes could indicate worker issue)
            // In production, you'd query for events with received_at > 5 minutes ago and processed_at IS NULL

            if (pendingCount > 0) {
                return Health.up()
                    .withDetail("status", "processing")
                    .withDetail("pendingEvents", pendingCount)
                    .withDetail("message", "Worker is processing events")
                    .build();
            }

            return Health.up()
                .withDetail("status", "idle")
                .withDetail("pendingEvents", 0)
                .withDetail("message", "No pending events")
                .build();

        } catch (Exception e) {
            return Health.down()
                .withDetail("error", e.getMessage())
                .build();
        }
    }
}

