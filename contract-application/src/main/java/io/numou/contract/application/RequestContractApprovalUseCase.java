package io.numou.contract.application;

import io.numou.contract.domain.*;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

public final class RequestContractApprovalUseCase {
    public record Command(String tenantId, UUID contractId, int revisionNumber, Instant effectiveAt,
                          List<ApprovalWorkflow.Assignee> assignees) {}
    public record ContractApprovalRequested(String tenantId, UUID contractId, UUID workflowId, int revisionNumber) {}
    private final ContractRepository contracts;
    private final ApprovalWorkflowRepository workflows;
    private final DomainEventPublisher events;
    private final Clock clock;
    public RequestContractApprovalUseCase(ContractRepository contracts, ApprovalWorkflowRepository workflows,
                                          DomainEventPublisher events, Clock clock) {
        this.contracts=Objects.requireNonNull(contracts); this.workflows=Objects.requireNonNull(workflows);
        this.events=Objects.requireNonNull(events); this.clock=Objects.requireNonNull(clock);
    }
    public UUID execute(Command command) {
        Objects.requireNonNull(command);
        Contract contract=contracts.findById(command.tenantId(),command.contractId())
            .orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
        if(contract.status()!=Contract.Status.IN_REVIEW) throw new IllegalStateException("Contract must be in review before approval");
        Contract.Revision revision=contract.revisions().stream().filter(r->r.number()==command.revisionNumber()).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Approval revision does not belong to contract"));
        Instant now=clock.instant();
        ApprovalWorkflow workflow=ApprovalWorkflow.create(command.tenantId(),contract.id(),revision.number(),
            command.effectiveAt(),command.assignees(),now);
        contract.transitionTo(Contract.Status.PENDING_APPROVAL);
        contracts.save(contract);
        workflows.save(workflow);
        events.publish(new ContractApprovalRequested(contract.tenantId(),contract.id(),workflow.id(),revision.number()));
        return workflow.id();
    }
}
