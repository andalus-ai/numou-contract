package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.*;
import org.junit.jupiter.api.*;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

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

    @BeforeAll static void initialize() {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(POSTGRES.getJdbcUrl()); dataSource.setUser(POSTGRES.getUsername());
        dataSource.setPassword(POSTGRES.getPassword());
        new ContractPostgresMigrationRunner(dataSource).migrate();
        unitOfWork = new JdbcContractUnitOfWork(dataSource);
        receipts = new JdbcCommandIdempotencyRepository(unitOfWork);
        inbox = new JdbcDomainEventInbox(unitOfWork);
        outbox = new JdbcDomainEventOutbox(unitOfWork, new EventPayloadCodec() {
            @Override public String encode(Map<String, Object> payload) { return "{}"; }
            @Override public Map<String, Object> decode(String json) { return Map.of(); }
        });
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

    @Test void inboxDeduplicatesAndTransactionCannotChangeTenant() {
        UUID eventId = UUID.randomUUID();
        unitOfWork.required(() -> {
            assertTrue(inbox.recordIfAbsent("tenant-a", "consumer-a", eventId));
            assertFalse(inbox.recordIfAbsent("tenant-a", "consumer-a", eventId));
            assertThrows(IllegalStateException.class, () -> receipts.find("tenant-b", "command", "key"));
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