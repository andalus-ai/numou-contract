package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.ContractAmendmentRepository;
import io.numou.contract.domain.ContractAmendment;
import java.util.Optional;
import java.util.UUID;

public final class JdbcContractAmendmentRepository extends AbstractJdbcAggregateRepository<ContractAmendment> implements ContractAmendmentRepository {
    public JdbcContractAmendmentRepository(JdbcAggregateSnapshotStore store, AggregateSnapshotCodec<ContractAmendment> codec) {
        super(store, "CONTRACTAMENDMENT", codec, ContractAmendment::tenantId, ContractAmendment::id,
                ContractAmendment::contractId, ContractAmendment::version);
    }
}
