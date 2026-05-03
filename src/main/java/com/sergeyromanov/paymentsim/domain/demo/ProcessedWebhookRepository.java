package com.sergeyromanov.paymentsim.domain.demo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedWebhookRepository extends JpaRepository<ProcessedWebhook, UUID> {

    boolean existsByEventId(String eventId);
}
