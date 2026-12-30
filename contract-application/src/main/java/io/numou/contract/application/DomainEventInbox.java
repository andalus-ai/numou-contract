package io.numou.contract.application;

import java.util.UUID;

/**
 * Consumer-side idempotency port. recordIfAbsent must be atomic and scoped by
 * consumer identity and tenant; true means this delivery was newly recorded.
 */
public interface DomainEventInbox {
    boolean recordIfAbsent(String tenantId, String consumerId, UUID eventId);
}
