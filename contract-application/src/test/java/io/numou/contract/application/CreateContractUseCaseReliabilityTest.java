package io.numou.contract.application;

import io.numou.contract.domain.Contract;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class CreateContractUseCaseReliabilityTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);

    @Test void retriesReplayTheOriginalContractWithoutRepeatingWritesOrEvents() {
        var contracts = new ContractStore();
        var receipts = new ReceiptStore();
        var eventCount = new AtomicInteger();
        var executor = new IdempotentCommandExecutor(work -> work.execute(), receipts, CLOCK);
        var useCase = new CreateContractUseCase(contracts, event -> eventCount.incrementAndGet(), executor, CLOCK);
        var command = new CreateContractUseCase.Command("tenant-a", "CTR-100", "GENERAL", "actor-a", "request-1");

        UUID created = useCase.execute(command);
        UUID replayed = useCase.execute(command);

        assertEquals(created, replayed);
        assertEquals(1, contracts.saveCount.get());
        assertEquals(1, eventCount.get());
        assertEquals(1, receipts.values.size());
    }

    @Test void reusingAnIdempotencyKeyForDifferentContractInputIsRejected() {
        var contracts = new ContractStore();
        var executor = new IdempotentCommandExecutor(work -> work.execute(), new ReceiptStore(), CLOCK);
        var useCase = new CreateContractUseCase(contracts, event -> {}, executor, CLOCK);

        useCase.execute(new CreateContractUseCase.Command("tenant-a", "CTR-100", "GENERAL", "actor-a", "request-1"));
        assertThrows(IdempotencyConflictException.class, () -> useCase.execute(
                new CreateContractUseCase.Command("tenant-a", "CTR-101", "GENERAL", "actor-a", "request-1")));
        assertEquals(1, contracts.saveCount.get());
    }

    private static final class ContractStore implements ContractRepository {
        private final Map<UUID, Contract> values = new HashMap<>();
        private final AtomicInteger saveCount = new AtomicInteger();
        @Override public Optional<Contract> findById(String tenantId, UUID id) {
            return Optional.ofNullable(values.get(id)).filter(c -> c.tenantId().equals(tenantId));
        }
        @Override public boolean existsByReference(String tenantId, String reference) {
            return values.values().stream().anyMatch(c -> c.tenantId().equals(tenantId) && c.reference().equals(reference));
        }
        @Override public void save(Contract contract) { values.put(contract.id(), contract); saveCount.incrementAndGet(); }
    }

    private static final class ReceiptStore implements CommandIdempotencyRepository {
        private final Map<String, CommandReceipt> values = new HashMap<>();
        private String key(String tenant, String command, String id) { return tenant + "|" + command + "|" + id; }
        @Override public Optional<CommandReceipt> find(String tenant, String command, String id) {
            return Optional.ofNullable(values.get(key(tenant, command, id)));
        }
        @Override public boolean insertIfAbsent(CommandReceipt receipt) {
            return values.putIfAbsent(key(receipt.tenantId(), receipt.commandName(), receipt.idempotencyKey()), receipt) == null;
        }
        @Override public void replace(CommandReceipt receipt) {
            values.put(key(receipt.tenantId(), receipt.commandName(), receipt.idempotencyKey()), receipt);
        }
    }
}
