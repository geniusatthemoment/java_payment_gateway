package com.sergeyromanov.paymentsim.web.dto;

import com.sergeyromanov.paymentsim.domain.payment.Payment;
import com.sergeyromanov.paymentsim.domain.payment.PaymentStatus;
import com.sergeyromanov.paymentsim.domain.payment.RiskDecision;

import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        String merchantPaymentId,
        long amountMinor,
        String currency,
        PaymentStatus status,
        RiskDecision riskDecision,
        String riskReason,
        Instant createdAt,
        Instant confirmedAt,
        Instant refundedAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getMerchantPaymentId(),
                payment.getAmountMinor(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getRiskDecision(),
                payment.getRiskReason(),
                payment.getCreatedAt(),
                payment.getConfirmedAt(),
                payment.getRefundedAt()
        );
    }
}
