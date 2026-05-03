package com.sergeyromanov.paymentsim.web;

import com.sergeyromanov.paymentsim.domain.demo.ProcessedWebhook;
import com.sergeyromanov.paymentsim.domain.demo.ProcessedWebhookRepository;
import com.sergeyromanov.paymentsim.domain.merchant.Merchant;
import com.sergeyromanov.paymentsim.domain.merchant.MerchantRepository;
import com.sergeyromanov.paymentsim.service.ApiException;
import com.sergeyromanov.paymentsim.service.SignatureService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/demo/merchant")
public class DemoMerchantWebhookController {

    private final MerchantRepository merchantRepository;
    private final ProcessedWebhookRepository processedWebhookRepository;
    private final SignatureService signatureService;

    public DemoMerchantWebhookController(
            MerchantRepository merchantRepository,
            ProcessedWebhookRepository processedWebhookRepository,
            SignatureService signatureService
    ) {
        this.merchantRepository = merchantRepository;
        this.processedWebhookRepository = processedWebhookRepository;
        this.signatureService = signatureService;
    }

    @PostMapping("/webhooks")
    public Map<String, Object> receiveWebhook(
            @RequestHeader("X-Event-Id") String eventId,
            @RequestHeader("X-Merchant-Id") UUID merchantId,
            @RequestHeader("X-Timestamp") String timestamp,
            @RequestHeader("X-Signature") String signature,
            @RequestBody String payload
    ) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "MERCHANT_NOT_FOUND", "Unknown merchant"));

        boolean valid = signatureService.verify(signature, merchant.getWebhookSecret(), timestamp, payload);
        if (!valid) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE", "Webhook signature is invalid");
        }

        ProcessedWebhook processedWebhook = new ProcessedWebhook();
        processedWebhook.setEventId(eventId);
        processedWebhook.setProcessedAt(Instant.now());

        try {
            processedWebhookRepository.save(processedWebhook);
            return Map.of("status", "processed", "eventId", eventId);
        } catch (DataIntegrityViolationException ignored) {
            return Map.of("status", "duplicate_ignored", "eventId", eventId);
        }
    }
}
