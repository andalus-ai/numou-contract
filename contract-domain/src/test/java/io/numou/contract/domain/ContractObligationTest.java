package io.numou.contract.domain;
import org.junit.jupiter.api.Test;import java.time.Instant;import static org.junit.jupiter.api.Assertions.*;
class ContractObligationTest {
 private final Instant created=Instant.parse("2026-01-01T00:00:00Z"),due=Instant.parse("2026-01-10T00:00:00Z");
 private ContractObligation create(){return ContractObligation.create("tenant-a",java.util.UUID.randomUUID(),1,"Deliver report","Quarterly report","party-a",due,created,"actor-a");}
 @Test void partialAndFinalFulfilmentAppendEvidence(){var o=create();o.recordFulfilment(new ContractObligation.FulfilmentEvidence("ev-1","actor-a","part",created),false);assertEquals(ContractObligation.Status.PARTIALLY_FULFILLED,o.status());o.recordFulfilment(new ContractObligation.FulfilmentEvidence("ev-2","actor-a","final",due),true);assertEquals(ContractObligation.Status.FULFILLED,o.status());assertEquals(2,o.evidence().size());assertThrows(IllegalStateException.class,()->o.waive("reason"));}
 @Test void overdueCanResumeAndBeFulfilled(){var o=create();assertThrows(IllegalStateException.class,()->o.markOverdue(created));o.markOverdue(due);o.start();assertEquals(ContractObligation.Status.IN_PROGRESS,o.status());}
 @Test void disputeRestoresPreviousState(){var o=create();o.start();o.dispute("delivery disputed");o.resolveDispute(created);assertEquals(ContractObligation.Status.IN_PROGRESS,o.status());}
 @Test void disputeResolutionRechecksDueDate(){var o=create();o.dispute("evidence challenged");o.resolveDispute(due);assertEquals(ContractObligation.Status.OVERDUE,o.status());}
 @Test void waiverRequiresReason(){var o=create();assertThrows(IllegalArgumentException.class,()->o.waive(" "));o.waive("released by agreement");assertEquals(ContractObligation.Status.WAIVED,o.status());}
}