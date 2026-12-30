package io.numou.contract.persistence.jdbc;

/** Explicit, version-aware codec supplied by the application composition root. */
public interface AggregateSnapshotCodec<T> {
    int schemaVersion();
    byte[] encode(T aggregate);
    T decode(int schemaVersion, byte[] snapshot);
}