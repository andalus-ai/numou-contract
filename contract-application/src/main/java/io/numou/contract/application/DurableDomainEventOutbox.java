package io.numou.contract.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Durable dispatch operations layered on the transactional append port. */
public interface DurableDomainEventOutbox extends DomainEventOutbox {
    List<OutboxDelivery> claimPending(String tenantId, String workerId, Instant now, Instant leaseUntil, int limit);
    void markPublished(String tenantId, UUID eventId, String workerId, UUID leaseToken, Instant publishedAt);
    void releaseForRetry(String tenantId, UUID eventId, String workerId, UUID leaseToken, Instant retryAt, String failureCode);
}