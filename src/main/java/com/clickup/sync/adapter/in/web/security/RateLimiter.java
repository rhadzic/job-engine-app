package com.clickup.sync.adapter.in.web.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter.
 * Tracks requests per API key/IP and enforces rate limits.
 *
 * In production, use:
 * - Redis-based rate limiter (distributed)
 * - Bucket4j library
 * - API Gateway rate limiting
 */
@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    private static final int MAX_REQUESTS_PER_MINUTE = 100;
    private static final Duration WINDOW_DURATION = Duration.ofMinutes(1);

    private final ConcurrentHashMap<String, RequestWindow> requestWindows = new ConcurrentHashMap<>();

    /**
     * Check if request is allowed for given key (IP, API key, etc.)
     *
     * @param key Identifier for rate limiting (IP address, API key, etc.)
     * @return RateLimitResult with decision and retry-after info
     */
    public RateLimitResult checkLimit(String key) {
        RequestWindow window = requestWindows.computeIfAbsent(key, k -> new RequestWindow());

        Instant now = Instant.now();

        // Reset window if expired
        synchronized (window) {
            if (now.isAfter(window.windowStart.plus(WINDOW_DURATION))) {
                window.reset(now);
            }
        }

        // Atomically increment and get NEW value
        int newCount = window.requestCount.incrementAndGet();

        if (newCount > MAX_REQUESTS_PER_MINUTE) {
            // Rate limit exceeded - decrement back since we're rejecting
            window.requestCount.decrementAndGet();

            long retryAfterSeconds = Duration.between(now, window.windowStart.plus(WINDOW_DURATION)).getSeconds();

            log.warn("🚫 Rate limit exceeded: key={}, count={}/{}, retryAfter={}s",
                key, newCount - 1, MAX_REQUESTS_PER_MINUTE, retryAfterSeconds);

            return new RateLimitResult(false, (int) retryAfterSeconds);
        }

        // Request allowed
        log.debug("✅ Rate limit check passed: key={}, count={}/{}",
            key, newCount, MAX_REQUESTS_PER_MINUTE);

        return new RateLimitResult(true, 0);
    }

    /**
     * Get current request count for a key.
     */
    public int getCurrentCount(String key) {
        RequestWindow window = requestWindows.get(key);
        return window != null ? window.requestCount.get() : 0;
    }

    /**
     * Clear all rate limit data (for testing).
     */
    public void clear() {
        requestWindows.clear();
    }

    /**
     * Rate limit decision result.
     */
    public record RateLimitResult(boolean allowed, int retryAfterSeconds) {}

    /**
     * Sliding window for request counting.
     */
    private static class RequestWindow {
        private Instant windowStart;
        private AtomicInteger requestCount;

        public RequestWindow() {
            reset(Instant.now());
        }

        public void reset(Instant newStart) {
            this.windowStart = newStart;
            this.requestCount = new AtomicInteger(0);
        }
    }
}

