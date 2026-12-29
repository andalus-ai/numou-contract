package io.numou.contract.application;

import java.util.Objects;

/** Keeps existing use cases transport-agnostic while routing publication through an outbox port. */
public final class OutboxBackedDomainEventPublisher implements DomainEventPublisher {
    private final DomainEventEnvelopeFactory envelopeFactory;
    private final DomainEventOutbox outbox;

    public OutboxBackedDomainEventPublisher(DomainEventEnvelopeFactory envelopeFactory, DomainEventOutbox outbox) {
        this.envelopeFactory = Objects.requireNonNull(envelopeFactory);
        this.outbox = Objects.requireNonNull(outbox);
    }

    @Override
    public void publish(Object event) {
        Objects.requireNonNull(event, "Event");
        DomainEventEnvelope envelope = Objects.requireNonNull(envelopeFactory.create(event),
                "Envelope factory must return an envelope");
        outbox.append(envelope);
    }
}
