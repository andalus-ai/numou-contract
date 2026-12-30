package io.numou.contract.application;

/** Maps an application/domain event to its stable, versioned integration contract. */
@FunctionalInterface
public interface DomainEventEnvelopeFactory {
    DomainEventEnvelope create(Object event);
}
