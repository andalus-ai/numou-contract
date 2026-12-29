package io.numou.contract.application;

import io.numou.contract.domain.*;
import java.time.Clock;
import java.util.*;

public final class FinalizeContractClosureUseCase {
    public record Command(String tenantId, UUID closureId, String actorReference,
            String approvalReference, String finalSettlementReference, String closureStatementReference) {}
    public record ContractClosed(String tenantId, UUID contractId, UUID closureId,
            Contract.Status contractStatus, String closureStatementReference) {}
    private final ContractRepository contracts;
    private final ContractClosureRepository closures;
    private final DomainEventPublisher events;
    private final Clock clock;
    public FinalizeContractClosureUseCase(ContractRepository contracts, ContractClosureRepository closures,
            DomainEventPublisher events, Clock clock) {
        this.contracts = Objects.requireNonNull(contracts); this.closures = Objects.requireNonNull(closures);
        this.events = Objects.requireNonNull(events); this.clock = Objects.requireNonNull(clock);
    }
    public void execute(Command c) {
        Objects.requireNonNull(c);
        ContractClosure closure = closures.findById(c.tenantId(), c.closureId())
                .orElseThrow(() -> new IllegalArgumentException("Closure not found in tenant scope"));
        Contract contract = contracts.findById(c.tenantId(), closure.contractId())
                .orElseThrow(() -> new IllegalArgumentException("Contract not found in tenant scope"));
        if (contract.revisions().stream().noneMatch(r -> r.number() == closure.sourceRevisionNumber()))
            throw new IllegalStateException("Closure source revision no longer belongs to contract");
        if (closure.status() == ContractClosure.Status.PROPOSED)
            closure.approve(c.actorReference(), c.approvalReference(), clock.instant());
        Contract.Status target = switch (closure.type()) {
            case EXPIRY -> Contract.Status.EXPIRED;
            case COMPLETION -> Contract.Status.COMPLETED;
            case MUTUAL_RESCISSION, TERMINATION_FOR_CAUSE, TERMINATION_FOR_CONVENIENCE -> Contract.Status.TERMINATED;
        };
        if (contract.status() != Contract.Status.ACTIVE && contract.status() != Contract.Status.EXECUTED
                && contract.status() != Contract.Status.SUSPENDED)
            throw new IllegalStateException("Contract is not in a closable state");
        if ((target == Contract.Status.EXPIRED || target == Contract.Status.COMPLETED)
                && contract.status() != Contract.Status.ACTIVE)
            throw new IllegalStateException("Expiry and completion require an active contract");
        closure.makeEffective(clock.instant(), c.finalSettlementReference(), c.closureStatementReference());
        contract.transitionTo(target);
        closures.save(closure); contracts.save(contract);
        events.publish(new ContractClosed(c.tenantId(), contract.id(), closure.id(), target,
                closure.closureStatementReference().orElseThrow()));
    }
}
