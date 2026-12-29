package io.numou.contract.application;

import io.numou.contract.domain.*;
import java.time.Clock;
import java.util.*;

public final class ProposeContractClosureUseCase {
    public record Command(String tenantId, UUID contractId, int sourceRevisionNumber,
            ContractClosure.Type type, String reason, String actorReference,
            java.time.Instant intendedEffectiveAt, List<ContractClosure.ObligationResolution> obligations,
            List<String> evidenceReferences) {}
    public record ContractClosureProposed(String tenantId, UUID contractId, UUID closureId, ContractClosure.Type type) {}
    private final ContractRepository contracts;
    private final ContractClosureRepository closures;
    private final DomainEventPublisher events;
    private final Clock clock;
    public ProposeContractClosureUseCase(ContractRepository contracts, ContractClosureRepository closures,
            DomainEventPublisher events, Clock clock) {
        this.contracts = Objects.requireNonNull(contracts); this.closures = Objects.requireNonNull(closures);
        this.events = Objects.requireNonNull(events); this.clock = Objects.requireNonNull(clock);
    }
    public UUID execute(Command c) {
        Objects.requireNonNull(c);
        Contract contract = contracts.findById(c.tenantId(), c.contractId())
                .orElseThrow(() -> new IllegalArgumentException("Contract not found in tenant scope"));
        if (contract.revisions().stream().noneMatch(r -> r.number() == c.sourceRevisionNumber()))
            throw new IllegalArgumentException("Source revision does not belong to contract");
        if (contract.status() != Contract.Status.EXECUTED && contract.status() != Contract.Status.ACTIVE
                && contract.status() != Contract.Status.SUSPENDED)
            throw new IllegalStateException("Only executed, active or suspended contracts can be closed");
        ContractClosure closure = ContractClosure.propose(c.tenantId(), contract.id(), c.sourceRevisionNumber(),
                c.type(), c.reason(), c.actorReference(), clock.instant(), c.intendedEffectiveAt(),
                c.obligations(), c.evidenceReferences());
        closures.save(closure);
        events.publish(new ContractClosureProposed(c.tenantId(), contract.id(), closure.id(), closure.type()));
        return closure.id();
    }
}
