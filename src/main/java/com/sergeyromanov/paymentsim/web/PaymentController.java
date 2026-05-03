package com.sergeyromanov.paymentsim.web;

import com.sergeyromanov.paymentsim.security.MerchantPrincipal;
import com.sergeyromanov.paymentsim.service.PaymentService;
import com.sergeyromanov.paymentsim.web.dto.PaymentCreateRequest;
import com.sergeyromanov.paymentsim.web.dto.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @AuthenticationPrincipal MerchantPrincipal principal,
            @RequestHeader("X-Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PaymentCreateRequest request
    ) {
        PaymentResponse response = PaymentResponse.from(
                paymentService.createPayment(principal.getMerchantId(), idempotencyKey, request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse getPayment(
            @AuthenticationPrincipal MerchantPrincipal principal,
            @PathVariable UUID paymentId
    ) {
        return PaymentResponse.from(paymentService.getPayment(principal.getMerchantId(), paymentId));
    }

    @PostMapping("/{paymentId}/confirm")
    public PaymentResponse confirmPayment(
            @AuthenticationPrincipal MerchantPrincipal principal,
            @PathVariable UUID paymentId,
            @RequestHeader("X-Idempotency-Key") String idempotencyKey
    ) {
        return PaymentResponse.from(paymentService.confirmPayment(principal.getMerchantId(), paymentId, idempotencyKey));
    }

    @PostMapping("/{paymentId}/refund")
    public PaymentResponse refundPayment(
            @AuthenticationPrincipal MerchantPrincipal principal,
            @PathVariable UUID paymentId,
            @RequestHeader("X-Idempotency-Key") String idempotencyKey
    ) {
        return PaymentResponse.from(paymentService.refundPayment(principal.getMerchantId(), paymentId, idempotencyKey));
    }
}
