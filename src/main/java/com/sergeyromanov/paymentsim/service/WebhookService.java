package com.sergeyromanov.paymentsim.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sergeyromanov.paymentsim.domain.payment.Payment;
import com.sergeyromanov.paymentsim.domain.webhook.WebhookEvent;
import com.sergeyromanov.paymentsim.domain.webhook.WebhookEventRepository;
import com.sergeyromanov.paymentsim.domain.webhook.WebhookStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class WebhookService {

    private final WebhookEventRepository repository;
    private final ObjectMapper objectMapper;

    public WebhookService(WebhookEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void enqueuePaymentEvent(Payment payment, String eventType) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventType", eventType);
        payload.put("paymentId", payment.getId());
        payload.put("merchantPaymentId", payment.getMerchantPaymentId());
        payload.put("status", payment.getStatus());
        payload.put("amountMinor", payment.getAmountMinor());
        payload.put("currency", payment.getCurrency());
        payload.put("occurredAt", Instant.now());

        WebhookEvent event = new WebhookEvent();
        event.setMerchantId(payment.getMerchantId());
        event.setPaymentId(payment.getId());
        event.setEventType(eventType);
        event.setPayload(toJson(payload));
        event.setStatus(WebhookStatus.PENDING);
        event.setAttempts(0);
        event.setNextAttemptAt(Instant.now());
        event.setCreatedAt(Instant.now());
        event.setUpdatedAt(Instant.now());
        repository.save(event);
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize webhook payload", e);
        }
    }
}
