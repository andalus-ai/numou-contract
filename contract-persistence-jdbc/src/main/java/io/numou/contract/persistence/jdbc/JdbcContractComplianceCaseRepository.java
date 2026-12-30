package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.ContractComplianceCaseRepository;
import io.numou.contract.domain.ContractComplianceCase;
import java.util.Optional;
import java.util.UUID;

public final class JdbcContractComplianceCaseRepository extends AbstractJdbcAggregateRepository<ContractComplianceCase> implements ContractComplianceCaseRepository {
    public JdbcContractComplianceCaseRepository(JdbcAggregateSnapshotStore store, AggregateSnapshotCodec<ContractComplianceCase> codec) {
        super(store, "CONTRACTCOMPLIANCECASE", codec, ContractComplianceCase::tenantId, ContractComplianceCase::id,
                ContractComplianceCase::contractId, ContractComplianceCase::version);
    }
}
