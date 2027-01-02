package io.numou.contract.application;

import io.numou.contract.domain.Contract;
import io.numou.contract.domain.Negotiation;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class StartNegotiationReliabilityTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-02T05:00:00Z"), ZoneOffset.UTC);

    @Test void identicalRetryReturnsSameNegotiationAndDoesNotRepeatWritesOrEvents() {
        Contract contract = contract();
        var contracts = new ContractStore(contract);
        var negotiations = new NegotiationStore();
        var receipts = new ReceiptStore();
        var eventCount = new AtomicInteger();
        var executor = new IdempotentCommandExecutor(work -> work.execute(), receipts, CLOCK);
        var useCase = new StartNegotiationUseCase(contracts, negotiations,
                event -> eventCount.incrementAndGet(), executor, CLOCK);
        var command = new StartNegotiationUseCase.Command("tenant-a", contract.id(), 1,
                "party-a", "party-b", "Please review", "start-001");

        UUID first = useCase.execute(command);
        UUID replay = useCase.execute(command);

        assertEquals(first, replay);
        assertEquals(1, contracts.saveCount.get());
        assertEquals(1, negotiations.values.size());
        assertEquals(1, eventCount.get());
        assertEquals(1, receipts.values.size());
    }

    @Test void sameKeyWithDifferentNegotiationInputIsRejected() {
        Contract contract = contract();
        var useCase = new StartNegotiationUseCase(new ContractStore(contract), new NegotiationStore(),
                event -> {}, new IdempotentCommandExecutor(work -> work.execute(), new ReceiptStore(), CLOCK), CLOCK);
        useCase.execute(new StartNegotiationUseCase.Command("tenant-a", contract.id(), 1,
                "party-a", "party-b", "First proposal", "start-001"));

        assertThrows(IdempotencyConflictException.class, () -> useCase.execute(
                new StartNegotiationUseCase.Command("tenant-a", contract.id(), 1,
                        "party-a", "party-b", "Changed proposal", "start-001")));
    }

    private static Contract contract() {
        Contract value = Contract.create("tenant-a", "CTR-NEG-1", "GENERAL");
        value.registerParty(new Contract.Party("party-a", Contract.PartyRole.FIRST_PARTY, Optional.empty(), false));
        value.registerParty(new Contract.Party("party-b", Contract.PartyRole.SECOND_PARTY, Optional.empty(), false));
        value.addRevision(Map.of("scope", "initial"), List.of(), "hash-1", "actor-a",
                Instant.parse("2027-01-02T04:00:00Z"));
        return value;
    }

    private static final class ContractStore implements ContractRepository {
        private final Contract contract;
        private final AtomicInteger saveCount = new AtomicInteger();
        private ContractStore(Contract contract) { this.contract = contract; }
        @Override public Optional<Contract> findById(String tenant, UUID id) {
            return contract.id().equals(id) && contract.tenantId().equals(tenant) ? Optional.of(contract) : Optional.empty();
        }
        @Override public boolean existsByReference(String tenant, String reference) {
            return contract.tenantId().equals(tenant) && contract.reference().equals(reference);
        }
        @Override public void save(Contract ignored) { saveCount.incrementAndGet(); }
    }

    private static final class NegotiationStore implements NegotiationRepository {
        private final Map<UUID, Negotiation> values = new HashMap<>();
        @Override public Optional<Negotiation> findById(String tenant, UUID id) {
            return Optional.ofNullable(values.get(id)).filter(n -> n.tenantId().equals(tenant));
        }
        @Override public void save(Negotiation negotiation) { values.put(negotiation.id(), negotiation); }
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
