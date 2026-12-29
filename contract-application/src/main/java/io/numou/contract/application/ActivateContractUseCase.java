package io.numou.contract.application;

import io.numou.contract.domain.Contract;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class ActivateContractUseCase {
    public record Command(String tenantId, UUID contractId) {}
    public record ContractActivated(String tenantId, UUID contractId) {}
    private final ContractRepository contracts; private final ContractExecutionRepository executions;
    private final DomainEventPublisher events; private final Clock clock;
    public ActivateContractUseCase(ContractRepository contracts, ContractExecutionRepository executions,
                                    DomainEventPublisher events, Clock clock) {
        this.contracts=Objects.requireNonNull(contracts); this.executions=Objects.requireNonNull(executions);
        this.events=Objects.requireNonNull(events); this.clock=Objects.requireNonNull(clock);
    }
    public void execute(Command command) {
        Objects.requireNonNull(command);
        Contract contract=contracts.findById(command.tenantId(),command.contractId())
            .orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
        if(contract.status()!=Contract.Status.EXECUTED) throw new IllegalStateException("Only an executed contract can be activated");
        var execution=executions.findByContractId(command.tenantId(),contract.id())
            .orElseThrow(()->new IllegalArgumentException("Execution record not found in tenant scope"));
        if(!execution.fullySigned()) throw new IllegalStateException("All required signatures must be recorded before activation");
        if(execution.effectiveAt().isAfter(clock.instant())) throw new IllegalStateException("Contract effective date has not been reached");
        contract.transitionTo(Contract.Status.ACTIVE);
        contracts.save(contract);
        events.publish(new ContractActivated(contract.tenantId(),contract.id()));
    }
}
