package io.numou.contract.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Durable idempotency receipt; stores a result reference, never an arbitrary serialized object. */
public record CommandReceipt(String tenantId, String commandName, String idempotencyKey,
        String requestHash, Status status, Optional<String> resultReference,
        Optional<String> failureCode, Instant createdAt, Instant updatedAt) {
    public enum Status { PROCESSING, COMPLETED, FAILED }
    public CommandReceipt {
        require(tenantId, "Tenant"); require(commandName, "Command name");
        require(idempotencyKey, "Idempotency key"); require(requestHash, "Request hash");
        Objects.requireNonNull(status); resultReference = normalize(resultReference);
        failureCode = normalize(failureCode); Objects.requireNonNull(createdAt); Objects.requireNonNull(updatedAt);
        if (updatedAt.isBefore(createdAt)) throw new IllegalArgumentException("Updated time precedes creation");
        if (status == Status.COMPLETED && resultReference.isEmpty())
            throw new IllegalArgumentException("Completed receipt requires a result reference");
        if (status != Status.COMPLETED && resultReference.isPresent())
            throw new IllegalArgumentException("Only completed receipts may contain a result reference");
        if (status != Status.FAILED && failureCode.isPresent())
            throw new IllegalArgumentException("Only failed receipts may contain a failure code");
    }
    public void verifySameRequest(String candidateHash) {
        if (!requestHash.equals(require(candidateHash, "Request hash")))
            throw new IdempotencyConflictException("Idempotency key was already used for a different request");
    }
    public CommandReceipt complete(String result, Instant at) {
        if (status != Status.PROCESSING) throw new IllegalStateException("Only processing receipts can complete");
        if (at.isBefore(updatedAt)) throw new IllegalArgumentException("Completion time precedes last update");
        return new CommandReceipt(tenantId, commandName, idempotencyKey, requestHash, Status.COMPLETED,
                Optional.of(require(result, "Result reference")), Optional.empty(), createdAt, at);
    }
    public CommandReceipt fail(String code, Instant at) {
        if (status != Status.PROCESSING) throw new IllegalStateException("Only processing receipts can fail");
        if (at.isBefore(updatedAt)) throw new IllegalArgumentException("Failure time precedes last update");
        return new CommandReceipt(tenantId, commandName, idempotencyKey, requestHash, Status.FAILED,
                Optional.empty(), Optional.of(require(code, "Failure code")), createdAt, at);
    }
    private static Optional<String> normalize(Optional<String> value) {
        return value == null || value.isEmpty() || value.get().isBlank() ? Optional.empty() : value;
    }
    private static String require(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value;
    }
}
