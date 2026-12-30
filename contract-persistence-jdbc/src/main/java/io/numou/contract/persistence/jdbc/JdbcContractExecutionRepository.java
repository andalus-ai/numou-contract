package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.ContractExecutionRepository;
import io.numou.contract.domain.ContractExecution;
import java.util.Optional;
import java.util.UUID;

public final class JdbcContractExecutionRepository extends AbstractJdbcAggregateRepository<ContractExecution> implements ContractExecutionRepository {
    public JdbcContractExecutionRepository(JdbcAggregateSnapshotStore store, AggregateSnapshotCodec<ContractExecution> codec) {
        super(store, "CONTRACTEXECUTION", codec, ContractExecution::tenantId, ContractExecution::id,
                ContractExecution::contractId, ContractExecution::version);
    }
    @Override public Optional<ContractExecution> findByContractId(String tenantId, UUID contractId) { return super.findByContractId(tenantId, contractId); }
}
