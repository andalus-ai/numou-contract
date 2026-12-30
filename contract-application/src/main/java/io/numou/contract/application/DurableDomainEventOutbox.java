package io.numou.contract.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Durable dispatch operations layered on the transactional append port. */
public interface DurableDomainEventOutbox extends DomainEventOutbox {
    List<OutboxDelivery> claimPending(String workerId, Instant now, Instant leaseUntil, int limit);
    void markPublished(UUID eventId, String workerId, Instant publishedAt);
    void releaseForRetry(UUID eventId, String workerId, Instant retryAt, String failureCode);
}
