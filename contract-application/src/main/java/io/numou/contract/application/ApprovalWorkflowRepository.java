package io.numou.contract.application;
import io.numou.contract.domain.ApprovalWorkflow;
import java.util.Optional;
import java.util.UUID;
public interface ApprovalWorkflowRepository {
    Optional<ApprovalWorkflow> findById(String tenantId, UUID workflowId);
    void save(ApprovalWorkflow workflow);
}
