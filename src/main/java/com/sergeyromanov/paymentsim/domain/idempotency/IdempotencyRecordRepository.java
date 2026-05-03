package com.sergeyromanov.paymentsim.domain.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, UUID> {

    Optional<IdempotencyRecord> findByMerchantIdAndOperationAndIdempotencyKey(
            UUID merchantId,
            IdempotencyOperation operation,
            String idempotencyKey
    );

    @Modifying
    @Query(value = """
            insert into idempotency_records (
                id, merchant_id, operation, idempotency_key, request_hash, status, created_at, updated_at
            ) values (
                :id, :merchantId, :operation, :idempotencyKey, :requestHash, 'PROCESSING', :now, :now
            ) on conflict do nothing
            """, nativeQuery = true)
    int tryInsert(
            @Param("id") UUID id,
            @Param("merchantId") UUID merchantId,
            @Param("operation") String operation,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("requestHash") String requestHash,
            @Param("now") Instant now
    );

    @Modifying
    @Query(value = """
            update idempotency_records
            set status = 'COMPLETED',
                resource_id = :resourceId,
                updated_at = :updatedAt
            where id = :id
            """, nativeQuery = true)
    int markCompleted(
            @Param("id") UUID id,
            @Param("resourceId") String resourceId,
            @Param("updatedAt") Instant updatedAt
    );
}
