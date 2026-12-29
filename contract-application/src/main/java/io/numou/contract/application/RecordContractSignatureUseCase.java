package io.numou.contract.application;

import io.numou.contract.domain.*;
import java.time.Clock;
import java.util.*;

public final class RecordContractSignatureUseCase {
    public record Command(String tenantId, UUID contractId, String partyReference, String actorReference,
                          String provider, String externalEvidenceReference, String revisionHash) {}
    public record ContractSignatureRecorded(String tenantId, UUID contractId, String partyReference, boolean fullySigned) {}
    private final ContractRepository contracts; private final ContractExecutionRepository executions;
    private final SignatoryAuthorityPolicy authority; private final DomainEventPublisher events; private final Clock clock;
    public RecordContractSignatureUseCase(ContractRepository contracts, ContractExecutionRepository executions,
        SignatoryAuthorityPolicy authority, DomainEventPublisher events, Clock clock) {
        this.contracts=Objects.requireNonNull(contracts); this.executions=Objects.requireNonNull(executions);
        this.authority=Objects.requireNonNull(authority); this.events=Objects.requireNonNull(events); this.clock=Objects.requireNonNull(clock);
    }
    public void execute(Command command) {
        Objects.requireNonNull(command);
        Contract contract=contracts.findById(command.tenantId(),command.contractId())
            .orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
        if(contract.status()!=Contract.Status.PENDING_EXECUTION) throw new IllegalStateException("Contract is not pending execution");
        ContractExecution execution=executions.findByContractId(command.tenantId(),contract.id())
            .orElseThrow(()->new IllegalArgumentException("Execution record not found in tenant scope"));
        Contract.Party party=contract.parties().stream().filter(p->p.reference().equals(command.partyReference())&&p.requiresSignature())
            .findFirst().orElseThrow(()->new IllegalArgumentException("Party is not a required signatory"));
        authority.assertMaySign(command.tenantId(),contract.id(),party.reference(),command.actorReference());
        execution.recordSignature(new ContractExecution.SignatureEvidence(party.reference(),command.actorReference(),
            command.provider(),command.externalEvidenceReference(),command.revisionHash(),clock.instant()));
        executions.save(execution);
        if(execution.fullySigned()) {
            contract.transitionTo(Contract.Status.EXECUTED);
            contracts.save(contract);
        }
        events.publish(new ContractSignatureRecorded(contract.tenantId(),contract.id(),party.reference(),execution.fullySigned()));
    }
}
