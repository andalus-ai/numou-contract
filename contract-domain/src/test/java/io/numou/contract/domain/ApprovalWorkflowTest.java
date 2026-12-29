package io.numou.contract.domain;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ApprovalWorkflowTest {
    private final Instant now=Instant.parse("2026-01-01T00:00:00Z");
    @Test void requiresEveryAssignedApproval() {
        var workflow=ApprovalWorkflow.create("tenant-a",UUID.randomUUID(),1,now,
            List.of(new ApprovalWorkflow.Assignee("a","party-a"),new ApprovalWorkflow.Assignee("b","party-b")),now);
        workflow.decide("a","party-a",true,"ok",now);
        assertFalse(workflow.allApproved());
        workflow.decide("b","party-b",true,"ok",now);
        assertTrue(workflow.allApproved());
    }
    @Test void onlyAssignedPartyCanDecideAndRejectionNeedsReason() {
        var workflow=ApprovalWorkflow.create("tenant-a",UUID.randomUUID(),1,now,
            List.of(new ApprovalWorkflow.Assignee("a","party-a")),now);
        assertThrows(IllegalArgumentException.class,()->workflow.decide("a","party-b",true,"",now));
        assertThrows(IllegalArgumentException.class,()->workflow.decide("a","party-a",false," ",now));
    }
    @Test void cannotDecideRequirementTwice() {
        var workflow=ApprovalWorkflow.create("tenant-a",UUID.randomUUID(),1,now,
            List.of(new ApprovalWorkflow.Assignee("a","party-a")),now);
        workflow.decide("a","party-a",true,"ok",now);
        assertThrows(IllegalStateException.class,()->workflow.decide("a","party-a",true,"again",now));
    }
}
