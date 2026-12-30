package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.ContractClosureRepository;
import io.numou.contract.domain.ContractClosure;
import java.util.Optional;
import java.util.UUID;

public final class JdbcContractClosureRepository extends AbstractJdbcAggregateRepository<ContractClosure> implements ContractClosureRepository {
    public JdbcContractClosureRepository(JdbcAggregateSnapshotStore store, AggregateSnapshotCodec<ContractClosure> codec) {
        super(store, "CONTRACTCLOSURE", codec, ContractClosure::tenantId, ContractClosure::id,
                ContractClosure::contractId, ContractClosure::version);
    }
}
