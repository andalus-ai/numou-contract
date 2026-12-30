package io.numou.contract.application;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class CommandReceiptTest {
    private static final Instant NOW = Instant.parse("2026-12-30T00:00:00Z");
    @Test void completionIsImmutableAndRequiresResultReference() {
        var receipt = new CommandReceipt("tenant", "contract.create", "key-1", "sha256:abc",
                CommandReceipt.Status.PROCESSING, null, null, NOW, NOW);
        var completed = receipt.complete("contract:123", NOW.plusSeconds(1));
        assertEquals(CommandReceipt.Status.PROCESSING, receipt.status());
        assertEquals(CommandReceipt.Status.COMPLETED, completed.status());
        assertEquals("contract:123", completed.resultReference().orElseThrow());
        assertThrows(IllegalStateException.class, () -> completed.complete("contract:456", NOW.plusSeconds(2)));
    }
    @Test void keyReuseWithDifferentPayloadIsConflict() {
        var receipt = new CommandReceipt("tenant", "contract.create", "key-1", "sha256:abc",
                CommandReceipt.Status.PROCESSING, null, null, NOW, NOW);
        assertDoesNotThrow(() -> receipt.verifySameRequest("sha256:abc"));
        assertThrows(IdempotencyConflictException.class, () -> receipt.verifySameRequest("sha256:other"));
    }
    @Test void failedReceiptCarriesOnlyStableFailureCode() {
        var receipt = new CommandReceipt("tenant", "contract.create", "key-1", "sha256:abc",
                CommandReceipt.Status.PROCESSING, null, null, NOW, NOW);
        var failed = receipt.fail("CONTRACT_VALIDATION_FAILED", NOW.plusSeconds(1));
        assertEquals("CONTRACT_VALIDATION_FAILED", failed.failureCode().orElseThrow());
        assertTrue(failed.resultReference().isEmpty());
    }
}
