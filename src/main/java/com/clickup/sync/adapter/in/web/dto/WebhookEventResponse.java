package com.clickup.sync.adapter.in.web.dto;

/**
 * Standard response for webhook endpoint.
 */
public class WebhookEventResponse {
    private String status;
    private String message;
    private String eventId;

    public WebhookEventResponse() {
    }

    public WebhookEventResponse(String status, String message, String eventId) {
        this.status = status;
        this.message = message;
        this.eventId = eventId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public static WebhookEventResponseBuilder builder() {
        return new WebhookEventResponseBuilder();
    }

    public static WebhookEventResponse accepted(String eventId) {
        return WebhookEventResponse.builder()
            .status("accepted")
            .message("Event received and queued for processing")
            .eventId(eventId)
            .build();
    }

    public static WebhookEventResponse duplicate(String eventId) {
        return WebhookEventResponse.builder()
            .status("duplicate")
            .message("Event already received (idempotency)")
            .eventId(eventId)
            .build();
    }

    public static class WebhookEventResponseBuilder {
        private String status;
        private String message;
        private String eventId;

        WebhookEventResponseBuilder() {
        }

        public WebhookEventResponseBuilder status(String status) {
            this.status = status;
            return this;
        }

        public WebhookEventResponseBuilder message(String message) {
            this.message = message;
            return this;
        }

        public WebhookEventResponseBuilder eventId(String eventId) {
            this.eventId = eventId;
            return this;
        }

        public WebhookEventResponse build() {
            return new WebhookEventResponse(status, message, eventId);
        }
    }
}

