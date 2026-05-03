package com.sergeyromanov.paymentsim.domain.webhook;

public enum WebhookStatus {
    PENDING,
    RETRY,
    DELIVERED,
    DEAD
}
