package io.numou.contract.domain;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ContractExecutionTest {
    private final Instant now=Instant.parse("2026-01-01T00:00:00Z");
    @Test void requiresAllPartiesAndExactRevisionHash() {
        var execution=ContractExecution.start("tenant-a",java.util.UUID.randomUUID(),2,"sha256:abc",now,Set.of("party-a","party-b"));
        assertThrows(IllegalArgumentException.class,()->execution.recordSignature(
            new ContractExecution.SignatureEvidence("party-a","actor-a","provider","evidence-a","sha256:wrong",now)));
        execution.recordSignature(new ContractExecution.SignatureEvidence("party-a","actor-a","provider","evidence-a","sha256:abc",now));
        assertFalse(execution.fullySigned());
        execution.recordSignature(new ContractExecution.SignatureEvidence("party-b","actor-b","provider","evidence-b","sha256:abc",now));
        assertTrue(execution.fullySigned());
        assertThrows(IllegalStateException.class,()->execution.recordSignature(
            new ContractExecution.SignatureEvidence("party-a","actor-a","provider","evidence-c","sha256:abc",now)));
    }
    @Test void rejectsNonSignatory() {
        var execution=ContractExecution.start("tenant-a",java.util.UUID.randomUUID(),1,"hash",now,Set.of("party-a"));
        assertThrows(IllegalArgumentException.class,()->execution.recordSignature(
            new ContractExecution.SignatureEvidence("party-b","actor-b","provider","evidence","hash",now)));
    }
}
