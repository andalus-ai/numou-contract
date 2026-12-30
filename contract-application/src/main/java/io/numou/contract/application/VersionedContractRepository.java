package io.numou.contract.application;

import io.numou.contract.domain.Contract;

/** Persistence extension for adapters that enforce compare-and-set aggregate versions. */
public interface VersionedContractRepository extends ContractRepository {
    void insert(Contract contract);
    void update(Contract contract, long expectedPersistedVersion) throws OptimisticLockingException;
}
