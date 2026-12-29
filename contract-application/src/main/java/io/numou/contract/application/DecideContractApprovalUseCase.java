package io.numou.contract.application;

import io.numou.contract.domain.*;
import java.time.Clock;
import java.util.*;

public final class DecideContractApprovalUseCase {
    public record Command(String tenantId, UUID workflowId, String requirementId, String approverPartyReference,
                          String actorReference, boolean approved, String comment) {}
    public record ContractApprovalDecided(String tenantId, UUID contractId, UUID workflowId, boolean approved) {}
    public record ContractReadyForExecution(String tenantId, UUID contractId, UUID executionId, int revisionNumber) {}
    private final ContractRepository contracts; private final ApprovalWorkflowRepository workflows;
    private final ContractExecutionRepository executions; private final ApprovalAuthorityPolicy authority;
    private final DomainEventPublisher events; private final Clock clock;
    public DecideContractApprovalUseCase(ContractRepository contracts, ApprovalWorkflowRepository workflows,
        ContractExecutionRepository executions, ApprovalAuthorityPolicy authority, DomainEventPublisher events, Clock clock) {
        this.contracts=Objects.requireNonNull(contracts); this.workflows=Objects.requireNonNull(workflows);
        this.executions=Objects.requireNonNull(executions); this.authority=Objects.requireNonNull(authority);
        this.events=Objects.requireNonNull(events); this.clock=Objects.requireNonNull(clock);
    }
    public void execute(Command command) {
        Objects.requireNonNull(command);
        ApprovalWorkflow workflow=workflows.findById(command.tenantId(),command.workflowId())
            .orElseThrow(()->new IllegalArgumentException("Approval workflow not found in tenant scope"));
        Contract contract=contracts.findById(command.tenantId(),workflow.contractId())
            .orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
        if(contract.status()!=Contract.Status.PENDING_APPROVAL) throw new IllegalStateException("Contract is not pending approval");
        authority.assertMayApprove(command.tenantId(),contract.id(),command.approverPartyReference(),command.actorReference());
        workflow.decide(command.requirementId(),command.approverPartyReference(),command.approved(),command.comment(),clock.instant());
        workflows.save(workflow);
        events.publish(new ContractApprovalDecided(command.tenantId(),contract.id(),workflow.id(),command.approved()));
        if(workflow.rejected()) {
            contract.transitionTo(Contract.Status.IN_REVIEW);
            contracts.save(contract);
            return;
        }
        if(workflow.allApproved()) {
            Contract.Revision revision=contract.revisions().stream().filter(r->r.number()==workflow.revisionNumber()).findFirst()
                .orElseThrow(()->new IllegalStateException("Approved revision is no longer available"));
            Set<String> requiredSignatories=contract.parties().stream().filter(Contract.Party::requiresSignature)
                .map(Contract.Party::reference).collect(java.util.stream.Collectors.toUnmodifiableSet());
            ContractExecution execution=ContractExecution.start(contract.tenantId(),contract.id(),revision.number(),
                revision.contentHash(),workflow.effectiveAt(),requiredSignatories);
            contract.transitionTo(Contract.Status.PENDING_EXECUTION);
            contracts.save(contract);
            executions.save(execution);
            events.publish(new ContractReadyForExecution(contract.tenantId(),contract.id(),execution.id(),revision.number()));
            if(execution.fullySigned()) {
                contract.transitionTo(Contract.Status.EXECUTED);
                contracts.save(contract);
            }
        }
    }
}
