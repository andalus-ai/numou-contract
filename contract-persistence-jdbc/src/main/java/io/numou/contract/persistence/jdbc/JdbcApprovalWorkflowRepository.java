package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.ApprovalWorkflowRepository;
import io.numou.contract.domain.ApprovalWorkflow;
import java.util.Optional;
import java.util.UUID;

public final class JdbcApprovalWorkflowRepository extends AbstractJdbcAggregateRepository<ApprovalWorkflow> implements ApprovalWorkflowRepository {
    public JdbcApprovalWorkflowRepository(JdbcAggregateSnapshotStore store, AggregateSnapshotCodec<ApprovalWorkflow> codec) {
        super(store, "APPROVALWORKFLOW", codec, ApprovalWorkflow::tenantId, ApprovalWorkflow::id,
                ApprovalWorkflow::contractId, ApprovalWorkflow::version);
    }
}
