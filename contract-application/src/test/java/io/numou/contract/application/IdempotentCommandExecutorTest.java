package io.numou.contract.application;

import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class IdempotentCommandExecutorTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-30T00:00:00Z"), ZoneOffset.UTC);

    @Test void repeatedCommandReplaysStoredResultWithoutExecutingAgain() {
        Map<String, CommandReceipt> store = new HashMap<>();
        CommandIdempotencyRepository repository = repository(store);
        IdempotentCommandExecutor executor = new IdempotentCommandExecutor(work -> work.execute(), repository, CLOCK);
        AtomicInteger executions = new AtomicInteger();

        UUID first = executor.execute("tenant", "contract.create", "key", "sha256:request",
                () -> { executions.incrementAndGet(); return UUID.randomUUID(); },
                UUID::toString, UUID::fromString);
        UUID replay = executor.execute("tenant", "contract.create", "key", "sha256:request",
                () -> { executions.incrementAndGet(); return UUID.randomUUID(); },
                UUID::toString, UUID::fromString);

        assertEquals(first, replay);
        assertEquals(1, executions.get());
    }

    @Test void sameKeyWithDifferentRequestHashIsRejected() {
        Map<String, CommandReceipt> store = new HashMap<>();
        var executor = new IdempotentCommandExecutor(work -> work.execute(), repository(store), CLOCK);
        executor.execute("tenant", "contract.create", "key", "sha256:first",
                () -> "contract:1", value -> value, value -> value);
        assertThrows(IdempotencyConflictException.class, () -> executor.execute(
                "tenant", "contract.create", "key", "sha256:second",
                () -> "contract:2", value -> value, value -> value));
    }

    private static CommandIdempotencyRepository repository(Map<String, CommandReceipt> store) {
        return new CommandIdempotencyRepository() {
            private String key(String tenant, String command, String id) { return tenant + "|" + command + "|" + id; }
            public Optional<CommandReceipt> find(String tenant, String command, String id) {
                return Optional.ofNullable(store.get(key(tenant, command, id)));
            }
            public boolean insertIfAbsent(CommandReceipt receipt) {
                return store.putIfAbsent(key(receipt.tenantId(), receipt.commandName(), receipt.idempotencyKey()), receipt) == null;
            }
            public void replace(CommandReceipt receipt) {
                store.put(key(receipt.tenantId(), receipt.commandName(), receipt.idempotencyKey()), receipt);
            }
        };
    }
}
