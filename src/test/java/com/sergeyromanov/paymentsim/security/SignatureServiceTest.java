package com.sergeyromanov.paymentsim.security;

import com.sergeyromanov.paymentsim.service.SignatureService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignatureServiceTest {

    private final SignatureService signatureService = new SignatureService();

    @Test
    void shouldVerifyValidSignature() {
        String secret = "demo-secret";
        String timestamp = "1714220000";
        String payload = "{\"status\":\"CONFIRMED\"}";

        String signature = signatureService.sign(secret, timestamp, payload);

        assertTrue(signatureService.verify(signature, secret, timestamp, payload));
    }

    @Test
    void shouldRejectInvalidSignature() {
        String secret = "demo-secret";
        String timestamp = "1714220000";
        String payload = "{\"status\":\"CONFIRMED\"}";

        String signature = signatureService.sign(secret, timestamp, payload);

        assertFalse(signatureService.verify(signature, secret, timestamp, payload + " "));
    }
}
