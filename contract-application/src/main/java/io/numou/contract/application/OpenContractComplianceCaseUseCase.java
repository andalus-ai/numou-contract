package io.numou.contract.application;

import io.numou.contract.domain.Contract;
import io.numou.contract.domain.ContractComplianceCase;
import java.time.Clock;
import java.util.*;

public final class OpenContractComplianceCaseUseCase {
    public record Command(String tenantId, UUID contractId, int sourceRevisionNumber, UUID obligationId,
            ContractComplianceCase.Kind kind, ContractComplianceCase.Severity severity, String title,
            String description, String reporterReference, List<String> evidenceReferences) {}
    public record ContractComplianceCaseOpened(String tenantId, UUID contractId, UUID caseId,
            ContractComplianceCase.Kind kind, ContractComplianceCase.Severity severity) {}

    private final ContractRepository contracts;
    private final ContractComplianceCaseRepository cases;
    private final DomainEventPublisher events;
    private final Clock clock;

    public OpenContractComplianceCaseUseCase(ContractRepository contracts, ContractComplianceCaseRepository cases,
            DomainEventPublisher events, Clock clock) {
        this.contracts = Objects.requireNonNull(contracts); this.cases = Objects.requireNonNull(cases);
        this.events = Objects.requireNonNull(events); this.clock = Objects.requireNonNull(clock);
    }

    public UUID execute(Command command) {
        Objects.requireNonNull(command);
        Contract contract = contracts.findById(command.tenantId(), command.contractId())
                .orElseThrow(() -> new IllegalArgumentException("Contract not found in tenant scope"));
        if (contract.revisions().stream().noneMatch(r -> r.number() == command.sourceRevisionNumber()))
            throw new IllegalArgumentException("Source revision does not belong to contract");
        ContractComplianceCase complianceCase = ContractComplianceCase.open(command.tenantId(), contract.id(),
                command.sourceRevisionNumber(), command.obligationId(), command.kind(), command.severity(),
                command.title(), command.description(), command.reporterReference(), command.evidenceReferences(),
                clock.instant());
        cases.save(complianceCase);
        events.publish(new ContractComplianceCaseOpened(command.tenantId(), contract.id(), complianceCase.id(),
                complianceCase.kind(), complianceCase.severity()));
        return complianceCase.id();
    }
}
