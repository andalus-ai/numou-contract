package io.numou.contract.application;
import io.numou.contract.domain.ContractExecution;
import java.util.Optional;
import java.util.UUID;
public interface ContractExecutionRepository {
    Optional<ContractExecution> findByContractId(String tenantId, UUID contractId);
    void save(ContractExecution execution);
}
