package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.*;
import org.junit.jupiter.api.*;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.Statement;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class JdbcPersistenceIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");
    private static JdbcContractUnitOfWork unitOfWork;
    private static JdbcCommandIdempotencyRepository receipts;
    private static JdbcDomainEventInbox inbox;
    private static JdbcDomainEventOutbox outbox;

    @BeforeAll static void initialize() throws Exception {
        PGSimpleDataSource migrationDataSource = dataSource(POSTGRES.getUsername(), POSTGRES.getPassword());
        new ContractPostgresMigrationRunner(migrationDataSource).migrate();
        try (Connection c = migrationDataSource.getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE ROLE contract_runtime LOGIN PASSWORD 'contract_runtime'");
            s.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO contract_runtime");
        }
        PGSimpleDataSource runtimeDataSource = dataSource("contract_runtime", "contract_runtime");
        unitOfWork = new JdbcContractUnitOfWork(runtimeDataSource);
        receipts = new JdbcCommandIdempotencyRepository(unitOfWork);
        inbox = new JdbcDomainEventInbox(unitOfWork);
        outbox = new JdbcDomainEventOutbox(unitOfWork, new EventPayloadCodec() {
            @Override public String encode(Map<String, Object> payload) { return "{}"; }
            @Override public Map<String, Object> decode(String json) { return Map.of(); }
        });
    }

    private static PGSimpleDataSource dataSource(String user, String password) {
        PGSimpleDataSource ds = new PGSimpleDataSource();
        ds.setURL(POSTGRES.getJdbcUrl()); ds.setUser(user); ds.setPassword(password);
        return ds;
    }

    @Test void persistsIdempotencyReceiptAndStableResultReference() {
        Instant now = Instant.parse("2026-12-30T00:00:00Z");
        CommandReceipt processing = new CommandReceipt("tenant-a", "contract.create", "key-1", "hash-1",
                CommandReceipt.Status.PROCESSING, Optional.empty(), Optional.empty(), now, now);
        unitOfWork.required(() -> { assertTrue(receipts.insertIfAbsent(processing)); return null; });
        unitOfWork.required(() -> {
            CommandReceipt found = receipts.find("tenant-a", "contract.create", "key-1").orElseThrow();
            receipts.replace(found.complete("contract:123", now.plusSeconds(1)));
            return null;
        });
        unitOfWork.required(() -> {
            assertEquals("contract:123", receipts.find("tenant-a", "contract.create", "key-1")
                    .orElseThrow().resultReference().orElseThrow());
            return null;
        });
    }

    @Test void inboxDeduplicatesAndRlsHidesOtherTenants() throws Exception {
        UUID eventId = UUID.randomUUID();
        unitOfWork.required(() -> {
            assertTrue(inbox.recordIfAbsent("tenant-a", "consumer-a", eventId));
            assertFalse(inbox.recordIfAbsent("tenant-a", "consumer-a", eventId));
            return null;
        });
        Instant now = Instant.now();
        CommandReceipt otherTenant = new CommandReceipt("tenant-b", "command", "other-key", "hash",
                CommandReceipt.Status.PROCESSING, Optional.empty(), Optional.empty(), now, now);
        unitOfWork.required(() -> { assertTrue(receipts.insertIfAbsent(otherTenant)); return null; });
        unitOfWork.required(() -> {
            try (var s = unitOfWork.connection("tenant-a").prepareStatement(
                    "SELECT count(*) FROM contract_command_receipt WHERE tenant_id='tenant-b'");
                 var r = s.executeQuery()) {
                assertTrue(r.next()); assertEquals(0, r.getLong(1));
            } catch (Exception e) { throw new AssertionError(e); }
            assertThrows(IllegalStateException.class, () -> receipts.find("tenant-b", "command", "other-key"));
            return null;
        });
    }

    @Test void outboxLeaseTokenFencesAcknowledgement() {
        UUID eventId = UUID.randomUUID();
        Instant occurred = Instant.now();
        DomainEventEnvelope event = new DomainEventEnvelope(eventId, "tenant-a", "contract.created.v1", 1,
                "Contract", "contract-1", occurred, Optional.empty(), Optional.empty(), Map.of());
        unitOfWork.required(() -> { outbox.append(event); return null; });
        Instant claimTime = Instant.now().plusSeconds(2);
        OutboxDelivery delivery = (OutboxDelivery) unitOfWork.required(() ->
                outbox.claimPending("tenant-a", "worker-a", claimTime, claimTime.plusSeconds(30), 10).getFirst());
        assertEquals(eventId, delivery.eventId());
        unitOfWork.required(() -> {
            assertThrows(IllegalStateException.class, () -> outbox.markPublished("tenant-a", eventId,
                    "worker-a", UUID.randomUUID(), Instant.now()));
            outbox.markPublished("tenant-a", eventId, "worker-a", delivery.leaseToken(), Instant.now());
            return null;
        });
    }
}