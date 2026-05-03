package com.sergeyromanov.paymentsim.service;

import com.sergeyromanov.paymentsim.domain.idempotency.IdempotencyOperation;
import com.sergeyromanov.paymentsim.domain.idempotency.IdempotencyRecord;
import com.sergeyromanov.paymentsim.domain.idempotency.IdempotencyRecordRepository;
import com.sergeyromanov.paymentsim.domain.idempotency.IdempotencyStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
public class IdempotencyService {

    private final IdempotencyRecordRepository repository;

    public IdempotencyService(IdempotencyRecordRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public <T> T execute(
            UUID merchantId,
            IdempotencyOperation operation,
            String idempotencyKey,
            String requestHash,
            Supplier<T> action,
            Function<T, String> resourceIdExtractor,
            Function<String, T> resourceLoader
    ) {
        Instant now = Instant.now();
        UUID recordId = UUID.randomUUID();
        int inserted = repository.tryInsert(
                recordId,
                merchantId,
                operation.name(),
                idempotencyKey,
                requestHash,
                now
        );

        if (inserted == 0) {
            return resolveDuplicateRequest(merchantId, operation, idempotencyKey, requestHash, resourceLoader);
        }

        T result = action.get();
        repository.markCompleted(recordId, resourceIdExtractor.apply(result), Instant.now());
        return result;
    }

    private <T> T resolveDuplicateRequest(
            UUID merchantId,
            IdempotencyOperation operation,
            String idempotencyKey,
            String requestHash,
            Function<String, T> resourceLoader
    ) {
        IdempotencyRecord existing = repository
                .findByMerchantIdAndOperationAndIdempotencyKey(merchantId, operation, idempotencyKey)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", "Idempotency key already exists"));

        if (!existing.getRequestHash().equals(requestHash)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "IDEMPOTENCY_KEY_REUSED",
                    "Same idempotency key was used with a different payload"
            );
        }

        if (existing.getStatus() == IdempotencyStatus.COMPLETED && existing.getResourceId() != null) {
            return resourceLoader.apply(existing.getResourceId());
        }

        throw new ApiException(
                HttpStatus.CONFLICT,
                "IDEMPOTENCY_IN_PROGRESS",
                "Request with this idempotency key is still processing"
        );
    }
}
