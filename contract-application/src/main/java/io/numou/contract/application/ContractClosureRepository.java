package io.numou.contract.application;

import io.numou.contract.domain.ContractClosure;
import java.util.Optional;
import java.util.UUID;

public interface ContractClosureRepository {
    Optional<ContractClosure> findById(String tenantId, UUID closureId);
    void save(ContractClosure closure);
}
