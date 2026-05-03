package com.sergeyromanov.paymentsim.config;

import com.sergeyromanov.paymentsim.domain.webhook.WebhookEventRepository;
import com.sergeyromanov.paymentsim.domain.webhook.WebhookStatus;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {

    public MetricsConfig(MeterRegistry meterRegistry, WebhookEventRepository webhookEventRepository) {
        Gauge.builder("payment_webhook_events", () -> webhookEventRepository.countByStatus(WebhookStatus.PENDING))
                .description("Number of pending webhook events")
                .tag("status", "PENDING")
                .register(meterRegistry);

        Gauge.builder("payment_webhook_events", () -> webhookEventRepository.countByStatus(WebhookStatus.RETRY))
                .description("Number of retrying webhook events")
                .tag("status", "RETRY")
                .register(meterRegistry);

        Gauge.builder("payment_webhook_events", () -> webhookEventRepository.countByStatus(WebhookStatus.DEAD))
                .description("Number of dead webhook events")
                .tag("status", "DEAD")
                .register(meterRegistry);
    }
}
