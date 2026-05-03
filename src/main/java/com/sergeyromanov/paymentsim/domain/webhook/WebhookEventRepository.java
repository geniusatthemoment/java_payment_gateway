package com.sergeyromanov.paymentsim.domain.webhook;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID> {

    @Query("""
            select e from WebhookEvent e
            where e.status in ('PENDING', 'RETRY')
              and e.nextAttemptAt <= :now
            order by e.createdAt asc
            """)
    List<WebhookEvent> findDueEvents(Instant now);

    long countByStatus(WebhookStatus status);
}
