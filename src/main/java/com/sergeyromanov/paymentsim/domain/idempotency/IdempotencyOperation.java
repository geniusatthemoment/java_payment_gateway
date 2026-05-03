package com.sergeyromanov.paymentsim.domain.idempotency;

public enum IdempotencyOperation {
    CREATE_PAYMENT,
    CONFIRM_PAYMENT,
    REFUND_PAYMENT
}
