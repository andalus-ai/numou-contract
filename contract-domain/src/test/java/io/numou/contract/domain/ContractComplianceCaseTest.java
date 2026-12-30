package io.numou.contract.domain;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ContractComplianceCaseTest {
    private static final Instant NOW = Instant.parse("2026-12-30T00:00:00Z");
    @Test void noticeResponseRemediationAndResolutionAreAudited() {
        var c = ContractComplianceCase.open("tenant", UUID.randomUUID(), 2, null,
                ContractComplianceCase.Kind.BREACH, ContractComplianceCase.Severity.HIGH,
                "Missed delivery", "Delivery obligation was not met", "party-a", List.of("evidence:1"), NOW);
        c.issueNotice(new ContractComplianceCase.Notice("BREACH_NOTICE", "party-b", NOW,
                NOW.plusSeconds(86400), "delivery:1", "legal-ops"));
        c.recordResponse(new ContractComplianceCase.Response("party-b", "Delivery was delayed",
                List.of("evidence:2"), NOW.plusSeconds(60)));
        c.beginRemediation("party-a", "plan:1", NOW.plusSeconds(120));
        c.resolve(ContractComplianceCase.ResolutionOutcome.REMEDIED, "resolution:1", "reviewer", NOW.plusSeconds(300));
        assertEquals(ContractComplianceCase.Status.RESOLVED, c.status());
        assertEquals(5, c.history().size());
        assertEquals(List.of("evidence:1", "evidence:2"), c.evidenceReferences());
    }
    @Test void cannotRespondWithoutNoticeOrCloseBeforeResolution() {
        var c = ContractComplianceCase.open("tenant", UUID.randomUUID(), 1, null,
                ContractComplianceCase.Kind.DISPUTE, ContractComplianceCase.Severity.MEDIUM,
                "Scope dispute", "", "party-a", List.of(), NOW);
        assertThrows(IllegalStateException.class, () -> c.recordResponse(
                new ContractComplianceCase.Response("party-b", "Response", List.of(), NOW)));
        assertThrows(IllegalStateException.class, () -> c.close("party-a", "closure:1", NOW));
    }
    @Test void duplicateEvidenceAndPostResolutionMutationAreRejected() {
        var c = ContractComplianceCase.open("tenant", UUID.randomUUID(), 1, null,
                ContractComplianceCase.Kind.NON_COMPLIANCE, ContractComplianceCase.Severity.LOW,
                "Missing report", "", "party-a", List.of("doc:1"), NOW);
        c.issueNotice(new ContractComplianceCase.Notice("COMPLIANCE_NOTICE", "party-b", NOW,
                NOW.plusSeconds(3600), "delivery:2", "party-a"));
        assertThrows(IllegalArgumentException.class, () -> c.recordResponse(
                new ContractComplianceCase.Response("party-b", "See same document", List.of("doc:1"), NOW)));
        c.resolve(ContractComplianceCase.ResolutionOutcome.NOT_SUBSTANTIATED, "resolution:2", "reviewer", NOW);
        assertThrows(IllegalStateException.class, () -> c.beginRemediation("party-a", "plan:2", NOW));
    }
}