package com.sergeyromanov.paymentsim.service;

import com.sergeyromanov.paymentsim.domain.idempotency.IdempotencyOperation;
import com.sergeyromanov.paymentsim.domain.payment.Payment;
import com.sergeyromanov.paymentsim.domain.payment.PaymentRepository;
import com.sergeyromanov.paymentsim.domain.payment.PaymentStatus;
import com.sergeyromanov.paymentsim.domain.payment.RiskDecision;
import com.sergeyromanov.paymentsim.web.dto.PaymentCreateRequest;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final FraudRulesEngine fraudRulesEngine;
    private final IdempotencyService idempotencyService;
    private final HashService hashService;
    private final WebhookService webhookService;
    private final MeterRegistry meterRegistry;

    public PaymentService(
            PaymentRepository paymentRepository,
            FraudRulesEngine fraudRulesEngine,
            IdempotencyService idempotencyService,
            HashService hashService,
            WebhookService webhookService,
            MeterRegistry meterRegistry
    ) {
        this.paymentRepository = paymentRepository;
        this.fraudRulesEngine = fraudRulesEngine;
        this.idempotencyService = idempotencyService;
        this.hashService = hashService;
        this.webhookService = webhookService;
        this.meterRegistry = meterRegistry;
    }

    public Payment createPayment(UUID merchantId, String idempotencyKey, PaymentCreateRequest request) {
        String hash = hashService.sha256(buildCreatePayloadSignature(request));
        return idempotencyService.execute(
                merchantId,
                IdempotencyOperation.CREATE_PAYMENT,
                idempotencyKey,
                hash,
                () -> createPaymentInternal(merchantId, request),
                payment -> payment.getId().toString(),
                resourceId -> findPaymentOwnedByMerchant(merchantId, UUID.fromString(resourceId))
        );
    }

    public Payment getPayment(UUID merchantId, UUID paymentId) {
        return findPaymentOwnedByMerchant(merchantId, paymentId);
    }

    public Payment confirmPayment(UUID merchantId, UUID paymentId, String idempotencyKey) {
        String hash = hashService.sha256(paymentId.toString());
        return idempotencyService.execute(
                merchantId,
                IdempotencyOperation.CONFIRM_PAYMENT,
                idempotencyKey,
                hash,
                () -> confirmPaymentInternal(merchantId, paymentId),
                payment -> payment.getId().toString(),
                resourceId -> findPaymentOwnedByMerchant(merchantId, UUID.fromString(resourceId))
        );
    }

    public Payment refundPayment(UUID merchantId, UUID paymentId, String idempotencyKey) {
        String hash = hashService.sha256(paymentId.toString());
        return idempotencyService.execute(
                merchantId,
                IdempotencyOperation.REFUND_PAYMENT,
                idempotencyKey,
                hash,
                () -> refundPaymentInternal(merchantId, paymentId),
                payment -> payment.getId().toString(),
                resourceId -> findPaymentOwnedByMerchant(merchantId, UUID.fromString(resourceId))
        );
    }

    private Payment createPaymentInternal(UUID merchantId, PaymentCreateRequest request) {
        if (paymentRepository.existsByMerchantIdAndMerchantPaymentId(merchantId, request.merchantPaymentId())) {
            throw new ApiException(HttpStatus.CONFLICT, "MERCHANT_PAYMENT_ALREADY_EXISTS", "merchantPaymentId already exists");
        }

        FraudRulesEngine.FraudCheckResult risk = fraudRulesEngine.evaluate(request);

        Payment payment = new Payment();
        payment.setMerchantId(merchantId);
        payment.setMerchantPaymentId(request.merchantPaymentId());
        payment.setAmountMinor(request.amountMinor());
        payment.setCurrency(request.currency().toUpperCase(Locale.ROOT));
        payment.setDescription(request.description());
        payment.setCustomerEmail(request.customerEmail());
        payment.setCustomerIp(request.customerIp());
        payment.setRiskDecision(risk.decision());
        payment.setRiskReason(risk.reason());
        payment.setStatus(risk.decision() == RiskDecision.BLOCK ? PaymentStatus.DECLINED : PaymentStatus.PENDING);
        payment.setCreatedAt(Instant.now());
        payment.setUpdatedAt(Instant.now());

        Payment saved;
        try {
            saved = paymentRepository.save(payment);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_CONFLICT", "Payment cannot be created due to a conflict");
        }

        if (saved.getStatus() == PaymentStatus.DECLINED) {
            meterRegistry.counter("payment_operations_total", "operation", "create", "result", "declined").increment();
            webhookService.enqueuePaymentEvent(saved, "PAYMENT_DECLINED");
        } else {
            meterRegistry.counter("payment_operations_total", "operation", "create", "result", "success").increment();
        }

        return saved;
    }

    private Payment confirmPaymentInternal(UUID merchantId, UUID paymentId) {
        Payment payment = findPaymentOwnedByMerchant(merchantId, paymentId);

        if (payment.getStatus() == PaymentStatus.CONFIRMED) {
            return payment;
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_PAYMENT_STATE", "Only PENDING payments can be confirmed");
        }

        payment.setStatus(PaymentStatus.CONFIRMED);
        payment.setConfirmedAt(Instant.now());
        payment.setUpdatedAt(Instant.now());
        Payment saved = paymentRepository.save(payment);
        meterRegistry.counter("payment_operations_total", "operation", "confirm", "result", "success").increment();
        webhookService.enqueuePaymentEvent(saved, "PAYMENT_CONFIRMED");
        return saved;
    }

    private Payment refundPaymentInternal(UUID merchantId, UUID paymentId) {
        Payment payment = findPaymentOwnedByMerchant(merchantId, paymentId);

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            return payment;
        }
        if (payment.getStatus() != PaymentStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_PAYMENT_STATE", "Only CONFIRMED payments can be refunded");
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAmountMinor(payment.getAmountMinor());
        payment.setRefundedAt(Instant.now());
        payment.setUpdatedAt(Instant.now());
        Payment saved = paymentRepository.save(payment);
        meterRegistry.counter("payment_operations_total", "operation", "refund", "result", "success").increment();
        webhookService.enqueuePaymentEvent(saved, "PAYMENT_REFUNDED");
        return saved;
    }

    private Payment findPaymentOwnedByMerchant(UUID merchantId, UUID paymentId) {
        return paymentRepository.findByIdAndMerchantId(paymentId, merchantId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment not found"));
    }

    private String buildCreatePayloadSignature(PaymentCreateRequest request) {
        return String.join("|",
                request.merchantPaymentId(),
                String.valueOf(request.amountMinor()),
                request.currency(),
                defaultString(request.description()),
                defaultString(request.customerEmail()),
                defaultString(request.customerIp())
        );
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }
}
