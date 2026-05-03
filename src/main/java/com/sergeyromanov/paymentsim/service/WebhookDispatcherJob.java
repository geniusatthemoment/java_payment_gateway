package com.sergeyromanov.paymentsim.service;

import com.sergeyromanov.paymentsim.domain.merchant.Merchant;
import com.sergeyromanov.paymentsim.domain.merchant.MerchantRepository;
import com.sergeyromanov.paymentsim.domain.webhook.WebhookEvent;
import com.sergeyromanov.paymentsim.domain.webhook.WebhookEventRepository;
import com.sergeyromanov.paymentsim.domain.webhook.WebhookStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.List;

@Component
public class WebhookDispatcherJob {

    private static final Logger log = LoggerFactory.getLogger(WebhookDispatcherJob.class);

    private final WebhookEventRepository webhookRepository;
    private final MerchantRepository merchantRepository;
    private final SignatureService signatureService;
    private final RestTemplate restTemplate;
    private final int maxAttempts;
    private final int initialBackoffSeconds;

    public WebhookDispatcherJob(
            WebhookEventRepository webhookRepository,
            MerchantRepository merchantRepository,
            SignatureService signatureService,
            RestTemplate restTemplate,
            @Value("${app.webhook.max-attempts:5}") int maxAttempts,
            @Value("${app.webhook.initial-backoff-seconds:10}") int initialBackoffSeconds
    ) {
        this.webhookRepository = webhookRepository;
        this.merchantRepository = merchantRepository;
        this.signatureService = signatureService;
        this.restTemplate = restTemplate;
        this.maxAttempts = maxAttempts;
        this.initialBackoffSeconds = initialBackoffSeconds;
    }

    @Scheduled(fixedDelayString = "${app.webhook.polling-ms:5000}")
    @Transactional
    public void dispatchDueEvents() {
        List<WebhookEvent> dueEvents = webhookRepository.findDueEvents(Instant.now());
        for (WebhookEvent event : dueEvents) {
            processSingleEvent(event);
        }
    }

    private void processSingleEvent(WebhookEvent event) {
        Merchant merchant = merchantRepository.findById(event.getMerchantId()).orElse(null);
        if (merchant == null || !merchant.isActive()) {
            markDead(event, "Merchant is missing or inactive");
            return;
        }

        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = signatureService.sign(merchant.getWebhookSecret(), timestamp, event.getPayload());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Event-Id", event.getId().toString());
        headers.set("X-Merchant-Id", merchant.getId().toString());
        headers.set("X-Timestamp", timestamp);
        headers.set("X-Signature", signature);

        HttpEntity<String> requestEntity = new HttpEntity<>(event.getPayload(), headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    merchant.getWebhookUrl(),
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                event.setStatus(WebhookStatus.DELIVERED);
                event.setUpdatedAt(Instant.now());
                event.setLastError(null);
                webhookRepository.save(event);
            } else {
                scheduleRetry(event, "Non-2xx response: " + response.getStatusCode().value());
            }
        } catch (RestClientException ex) {
            scheduleRetry(event, ex.getMessage());
        }
    }

    private void scheduleRetry(WebhookEvent event, String error) {
        int nextAttempts = event.getAttempts() + 1;
        event.setAttempts(nextAttempts);
        event.setUpdatedAt(Instant.now());
        event.setLastError(trim(error));

        if (nextAttempts >= maxAttempts) {
            event.setStatus(WebhookStatus.DEAD);
            webhookRepository.save(event);
            log.warn("Webhook event {} moved to DEAD after {} attempts", event.getId(), nextAttempts);
            return;
        }

        long delaySeconds = (long) initialBackoffSeconds * (1L << Math.max(0, nextAttempts - 1));
        event.setStatus(WebhookStatus.RETRY);
        event.setNextAttemptAt(Instant.now().plusSeconds(delaySeconds));
        webhookRepository.save(event);
        log.info("Webhook event {} retry scheduled in {} seconds", event.getId(), delaySeconds);
    }

    private void markDead(WebhookEvent event, String reason) {
        event.setStatus(WebhookStatus.DEAD);
        event.setLastError(trim(reason));
        event.setUpdatedAt(Instant.now());
        webhookRepository.save(event);
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        if (value.length() <= 400) {
            return value;
        }
        return value.substring(0, 400);
    }
}
