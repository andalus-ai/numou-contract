package io.numou.contract.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record OutboxDelivery(UUID eventId, String tenantId, DomainEventEnvelope envelope,
        String leaseOwner, UUID leaseToken, Instant leaseUntil, int attempt) {
    public OutboxDelivery {
        Objects.requireNonNull(eventId); Objects.requireNonNull(envelope); Objects.requireNonNull(leaseToken);
        require(tenantId, "Tenant"); require(leaseOwner, "Lease owner"); Objects.requireNonNull(leaseUntil);
        if (!tenantId.equals(envelope.tenantId()) || !eventId.equals(envelope.eventId()))
            throw new IllegalArgumentException("Delivery identity must match its envelope");
        if (attempt < 1) throw new IllegalArgumentException("Attempt must be positive");
    }
    private static String require(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value;
    }
}