package com.sergeyromanov.paymentsim.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HashServiceTest {

    private final HashService hashService = new HashService();

    @Test
    void shouldCreateStableHash() {
        String hash1 = hashService.sha256("same-payload");
        String hash2 = hashService.sha256("same-payload");

        assertEquals(hash1, hash2);
    }

    @Test
    void shouldCreateDifferentHashForDifferentPayloads() {
        String hash1 = hashService.sha256("payload-1");
        String hash2 = hashService.sha256("payload-2");

        assertNotEquals(hash1, hash2);
    }
}
