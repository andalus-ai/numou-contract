package io.numou.contract.application;

import io.numou.contract.domain.ContractComplianceCase;
import java.time.Clock;
import java.util.*;

public final class ManageContractComplianceCaseUseCase {
    public enum Action { ISSUE_NOTICE, RECORD_RESPONSE, BEGIN_REMEDIATION, RESOLVE, CLOSE }
    public record Command(String tenantId, UUID caseId, String actorReference, Action action,
            String noticeType, String recipientReference, java.time.Instant responseDueAt,
            String deliveryReference, String summary, List<String> evidenceReferences,
            String planReference, ContractComplianceCase.ResolutionOutcome resolutionOutcome,
            String resolutionReference, String closureReference) {}
    public record ContractComplianceCaseChanged(String tenantId, UUID contractId, UUID caseId,
            ContractComplianceCase.Status status, long version) {}

    private final ContractComplianceCaseRepository cases;
    private final DomainEventPublisher events;
    private final Clock clock;

    public ManageContractComplianceCaseUseCase(ContractComplianceCaseRepository cases, DomainEventPublisher events, Clock clock) {
        this.cases = Objects.requireNonNull(cases); this.events = Objects.requireNonNull(events); this.clock = Objects.requireNonNull(clock);
    }

    public void execute(Command command) {
        Objects.requireNonNull(command);
        ContractComplianceCase complianceCase = cases.findById(command.tenantId(), command.caseId())
                .orElseThrow(() -> new IllegalArgumentException("Compliance case not found in tenant scope"));
        switch (command.action()) {
            case ISSUE_NOTICE -> complianceCase.issueNotice(new ContractComplianceCase.Notice(
                    command.noticeType(), command.recipientReference(), clock.instant(),
                    command.responseDueAt(), command.deliveryReference(), command.actorReference()));
            case RECORD_RESPONSE -> complianceCase.recordResponse(new ContractComplianceCase.Response(
                    command.actorReference(), command.summary(), command.evidenceReferences(), clock.instant()));
            case BEGIN_REMEDIATION -> complianceCase.beginRemediation(command.actorReference(), command.planReference(), clock.instant());
            case RESOLVE -> complianceCase.resolve(command.resolutionOutcome(), command.resolutionReference(), command.actorReference(), clock.instant());
            case CLOSE -> complianceCase.close(command.actorReference(), command.closureReference(), clock.instant());
        }
        cases.save(complianceCase);
        events.publish(new ContractComplianceCaseChanged(command.tenantId(), complianceCase.contractId(),
                complianceCase.id(), complianceCase.status(), complianceCase.version()));
    }
}
