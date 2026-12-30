package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.ContractObligationRepository;
import io.numou.contract.domain.ContractObligation;
import java.util.Optional;
import java.util.UUID;

public final class JdbcContractObligationRepository extends AbstractJdbcAggregateRepository<ContractObligation> implements ContractObligationRepository {
    public JdbcContractObligationRepository(JdbcAggregateSnapshotStore store, AggregateSnapshotCodec<ContractObligation> codec) {
        super(store, "CONTRACTOBLIGATION", codec, ContractObligation::tenantId, ContractObligation::id,
                ContractObligation::contractId, ContractObligation::version);
    }
}
