package com.clickup.sync.adapter.in.web;

import com.clickup.sync.adapter.in.web.dto.WebhookEventRequest;
import com.clickup.sync.adapter.in.web.dto.WebhookEventResponse;
import com.clickup.sync.adapter.in.web.security.RateLimiter;
import com.clickup.sync.adapter.in.web.security.WebhookSignatureValidator;
import com.clickup.sync.application.port.in.IngestWebhookUseCase;
import com.clickup.sync.domain.model.RawEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for ClickUp webhook ingestion.
 * Handles incoming webhook events with HMAC signature validation and rate limiting.
 */
@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final IngestWebhookUseCase ingestWebhookUseCase;
    private final WebhookSignatureValidator signatureValidator;
    private final RateLimiter rateLimiter;
    private final ObjectMapper objectMapper;

    public WebhookController(
        IngestWebhookUseCase ingestWebhookUseCase,
        WebhookSignatureValidator signatureValidator,
        RateLimiter rateLimiter,
        ObjectMapper objectMapper
    ) {
        this.ingestWebhookUseCase = ingestWebhookUseCase;
        this.signatureValidator = signatureValidator;
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
    }

    /**
     * Handle ClickUp webhook events.
     *
     * @param signature HMAC-SHA256 signature from X-ClickUp-Signature header
     * @param eventId Unique event identifier from X-ClickUp-Event-Id header
     * @param eventType Event type from X-ClickUp-Event-Type header
     * @param rawBody Raw JSON request body as string
     * @param request HTTP request for IP extraction
     * @return WebhookEventResponse with acceptance status
     */
    @PostMapping("/clickup")
    public ResponseEntity<WebhookEventResponse> handleClickUpWebhook(
        @RequestHeader(value = "X-ClickUp-Signature", required = false) String signature,
        @RequestHeader(value = "X-ClickUp-Event-Id", required = false) String eventId,
        @RequestHeader(value = "X-ClickUp-Event-Type", required = false) String eventType,
        @RequestBody String rawBody,
        HttpServletRequest request
    ) {
        log.info("Received webhook: eventId={}, eventType={}", eventId, eventType);

        // 0. Rate limiting check (by IP or workspace)
        String clientIp = getClientIp(request);
        RateLimiter.RateLimitResult rateLimitResult = rateLimiter.checkLimit(clientIp);

        if (!rateLimitResult.allowed()) {
            log.warn("🚫 Rate limit exceeded: ip={}, retryAfter={}s", clientIp, rateLimitResult.retryAfterSeconds());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(rateLimitResult.retryAfterSeconds()))
                .body(WebhookEventResponse.builder()
                    .status("rate_limited")
                    .message("Rate limit exceeded. Retry after " + rateLimitResult.retryAfterSeconds() + " seconds")
                    .eventId(eventId)
                    .build());
        }

        // 1. Validate HMAC signature (security)
        if (!signatureValidator.isValidSignature(rawBody, signature)) {
            log.warn("Invalid webhook signature rejected: eventId={}", eventId);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(WebhookEventResponse.builder()
                    .status("unauthorized")
                    .message("Invalid signature")
                    .eventId(eventId)
                    .build());
        }

        try {
            // 2. Parse request body
            WebhookEventRequest webhookRequest = objectMapper.readValue(rawBody, WebhookEventRequest.class);

            // 3. Use eventId from body if not in header (fallback)
            String finalEventId = eventId != null ? eventId : webhookRequest.getEventId();
            String finalEventType = eventType != null ? eventType : webhookRequest.getEventType();

            // 4. Check for duplicate BEFORE ingestion
            if (ingestWebhookUseCase.isDuplicate(finalEventId)) {
                log.info("Duplicate webhook detected: eventId={}", finalEventId);
                return ResponseEntity.ok(WebhookEventResponse.duplicate(finalEventId));
            }

            // 5. Ingest event (idempotency handled in use case)
            RawEvent savedEvent = ingestWebhookUseCase.ingest(
                finalEventId,
                finalEventType,
                webhookRequest.getWorkspaceId(),
                webhookRequest.getTaskId(),
                webhookRequest.getOccurredAt(),
                webhookRequest.toPayloadMap()
            );


            // 6. Return success response
            log.info("Webhook accepted: eventId={}, id={}", finalEventId, savedEvent.getId());
            return ResponseEntity.ok(WebhookEventResponse.accepted(finalEventId));

        } catch (JsonProcessingException e) {
            log.error("Failed to parse webhook JSON: eventId={}", eventId, e);
            return ResponseEntity.badRequest()
                .body(WebhookEventResponse.builder()
                    .status("error")
                    .message("Invalid JSON payload")
                    .eventId(eventId)
                    .build());

        } catch (Exception e) {
            log.error("Error processing webhook: eventId={}", eventId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(WebhookEventResponse.builder()
                    .status("error")
                    .message("Internal server error")
                    .eventId(eventId)
                    .build());
        }
    }

    /**
     * Health check endpoint for webhook service.
     */
    @GetMapping("/clickup/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Webhook endpoint is healthy");
    }

    /**
     * Extract client IP address from request.
     * Handles X-Forwarded-For header for proxied requests.
     */
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

