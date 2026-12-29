package io.numou.contract.application;

/**
 * Persistence port. append must participate in the same transaction as the
 * aggregate write; uniqueness of eventId is enforced by the implementation.
 */
public interface DomainEventOutbox {
    void append(DomainEventEnvelope event);
}
