package com.clickup.sync.adapter.in.web.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * HMAC-SHA256 signature validator for webhook security.
 * Validates that webhook events truly come from ClickUp.
 */
@Component
public class WebhookSignatureValidator {

    private static final Logger log = LoggerFactory.getLogger(WebhookSignatureValidator.class);
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String SIGNATURE_PREFIX = "sha256=";

    private final String webhookSecret;

    public WebhookSignatureValidator(
        @Value("${clickup.webhook.secret}") String webhookSecret
    ) {
        this.webhookSecret = webhookSecret;
    }

    /**
     * Validate HMAC-SHA256 signature from X-ClickUp-Signature header.
     *
     * @param rawBody The raw request body (JSON string)
     * @param receivedSignature Signature from X-ClickUp-Signature header
     * @return true if signature is valid
     */
    public boolean isValidSignature(String rawBody, String receivedSignature) {
        if (rawBody == null || receivedSignature == null) {
            log.warn("Missing body or signature for validation");
            return false;
        }

        try {
            // Debug logging
            log.debug("Raw body length: {} bytes", rawBody.length());
            log.debug("Raw body (first 200 chars): {}", rawBody.length() > 200 ? rawBody.substring(0, 200) : rawBody);
            log.debug("Received signature header: {}", receivedSignature);

            // Calculate expected signature
            String calculatedSignature = calculateHmacSha256(rawBody, webhookSecret);
            log.debug("Calculated signature: {}", calculatedSignature);

            // Remove "sha256=" prefix from received signature if present
            String cleanReceivedSignature = receivedSignature.startsWith(SIGNATURE_PREFIX)
                ? receivedSignature.substring(SIGNATURE_PREFIX.length())
                : receivedSignature;

            log.debug("Clean received signature: {}", cleanReceivedSignature);

            // Constant-time comparison to prevent timing attacks
            boolean isValid = MessageDigest.isEqual(
                calculatedSignature.getBytes(StandardCharsets.UTF_8),
                cleanReceivedSignature.getBytes(StandardCharsets.UTF_8)
            );

            if (!isValid) {
                log.warn("Invalid webhook signature detected. Expected: {}, Received: {}",
                    calculatedSignature, cleanReceivedSignature);
            } else {
                log.info("✅ Webhook signature validated successfully");
            }

            return isValid;

        } catch (Exception e) {
            log.error("Error validating webhook signature", e);
            return false;
        }
    }

    /**
     * Calculate HMAC-SHA256 signature.
     */
    private String calculateHmacSha256(String data, String secret)
        throws NoSuchAlgorithmException, InvalidKeyException {

        Mac mac = Mac.getInstance(HMAC_SHA256);
        SecretKeySpec secretKeySpec = new SecretKeySpec(
            secret.getBytes(StandardCharsets.UTF_8),
            HMAC_SHA256
        );
        mac.init(secretKeySpec);

        byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

        // Convert to hex string
        return bytesToHex(hmacBytes);
    }

    /**
     * Convert byte array to hex string.
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}

