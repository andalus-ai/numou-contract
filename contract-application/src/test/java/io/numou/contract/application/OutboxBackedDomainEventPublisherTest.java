package io.numou.contract.application;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class OutboxBackedDomainEventPublisherTest {
    record ContractActivated(String tenantId, UUID contractId) {}

    @Test void publisherMapsAndAppendsVersionedEnvelope() {
        var event = new ContractActivated("tenant-a", UUID.randomUUID());
        var envelope = new DomainEventEnvelope(UUID.randomUUID(), "tenant-a",
                "contract.activated", 1, "contract", event.contractId().toString(),
                Instant.parse("2026-12-30T00:00:00Z"), Optional.of("correlation-1"),
                Optional.empty(), Map.of("contractId", event.contractId().toString()));
        AtomicReference<DomainEventEnvelope> appended = new AtomicReference<>();
        DomainEventPublisher publisher = new OutboxBackedDomainEventPublisher(
                ignored -> envelope, appended::set);

        publisher.publish(event);

        assertEquals(envelope, appended.get());
        assertEquals(1, appended.get().schemaVersion());
        assertEquals("tenant-a", appended.get().tenantId());
    }

    @Test void envelopeDefensivelyCopiesPayloadAndValidatesVersion() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "ACTIVE");
        var envelope = new DomainEventEnvelope(UUID.randomUUID(), "tenant-a",
                "contract.activated", 1, "contract", "contract-1", Instant.now(),
                Optional.empty(), Optional.empty(), payload);
        payload.put("status", "TERMINATED");
        assertEquals("ACTIVE", envelope.payload().get("status"));
        assertThrows(UnsupportedOperationException.class, () -> envelope.payload().put("x", "y"));
        assertThrows(IllegalArgumentException.class, () -> new DomainEventEnvelope(UUID.randomUUID(),
                "tenant-a", "contract.activated", 0, "contract", "contract-1", Instant.now(),
                Optional.empty(), Optional.empty(), Map.of()));
    }

    @Test void publisherRejectsUnmappedEvents() {
        var publisher = new OutboxBackedDomainEventPublisher(ignored -> null, ignored -> fail("Must not append"));
        assertThrows(NullPointerException.class, () -> publisher.publish(new Object()));
    }
}
