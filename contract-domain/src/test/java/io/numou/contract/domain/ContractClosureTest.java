package io.numou.contract.domain;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ContractClosureTest {
    private static final Instant NOW = Instant.parse("2026-12-30T00:00:00Z");
    @Test void approvalAndEffectiveClosureAreSeparateSteps() {
        var closure = ContractClosure.propose("tenant", UUID.randomUUID(), 3,
                ContractClosure.Type.MUTUAL_RESCISSION, "Mutual agreement", "party-a", NOW,
                NOW.plusSeconds(3600), List.of(), List.of("document:closure"));
        assertEquals(ContractClosure.Status.PROPOSED, closure.status());
        closure.approve("approver", "approval:1", NOW.plusSeconds(10));
        assertEquals(ContractClosure.Status.APPROVED, closure.status());
        assertThrows(IllegalArgumentException.class, () -> closure.makeEffective(NOW.plusSeconds(100),
                null, "statement:1"));
        closure.makeEffective(NOW.plusSeconds(3600), "settlement:1", "statement:1");
        assertEquals(ContractClosure.Status.EFFECTIVE, closure.status());
        assertEquals("settlement:1", closure.finalSettlementReference().orElseThrow());
    }
    @Test void duplicateObligationDispositionAndPrematureApprovalAreRejected() {
        UUID obligation = UUID.randomUUID();
        var resolution = new ContractClosure.ObligationResolution(obligation,
                ContractClosure.ObligationDisposition.REMAINS_OUTSTANDING, "decision:1", "Transferred to successor");
        assertThrows(IllegalArgumentException.class, () -> ContractClosure.propose("tenant", UUID.randomUUID(), 1,
                ContractClosure.Type.COMPLETION, "Completed", "party-a", NOW, NOW,
                List.of(resolution, resolution), List.of()));
        var closure = ContractClosure.propose("tenant", UUID.randomUUID(), 1,
                ContractClosure.Type.EXPIRY, "Term ended", "party-a", NOW, NOW, List.of(), List.of());
        assertThrows(IllegalStateException.class, () -> closure.makeEffective(NOW, null, "statement:2"));
    }
}
