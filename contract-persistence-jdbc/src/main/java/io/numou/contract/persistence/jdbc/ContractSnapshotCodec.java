package io.numou.contract.persistence.jdbc;

import io.numou.contract.domain.Contract;

/** Explicit serialization boundary; the adapter never reflects over domain objects. */
public interface ContractSnapshotCodec {
    byte[] encode(Contract contract);
    Contract decode(byte[] snapshot);
}