package io.numou.contract.application;

/** Raised when an aggregate update is based on a stale persisted version. */
public final class OptimisticLockingException extends RuntimeException {
    public OptimisticLockingException(String aggregateType, String aggregateId, long expectedVersion) {
        super("Stale " + aggregateType + " " + aggregateId + "; expected version " + expectedVersion);
    }
}
