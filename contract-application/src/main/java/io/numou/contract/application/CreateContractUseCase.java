package io.numou.contract.application;

import io.numou.contract.domain.Contract;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

public final class CreateContractUseCase {
    public record Command(String tenantId, String reference, String type, String actorReference, String idempotencyKey) {
        public Command {
            if (tenantId == null || tenantId.isBlank() || reference == null || reference.isBlank()
                    || type == null || type.isBlank() || actorReference == null || actorReference.isBlank()
                    || idempotencyKey == null || idempotencyKey.isBlank()) {
                throw new IllegalArgumentException("Tenant, reference, type, actor, and idempotency key are required");
            }
        }
    }
    public record ContractCreated(UUID contractId, String tenantId, String actorReference, Instant occurredAt) {}

    private static final String COMMAND_NAME = "contract.create";
    private final ContractRepository repository;
    private final DomainEventPublisher events;
    private final IdempotentCommandExecutor idempotentCommands;
    private final Clock clock;

    /** Compatibility constructor for simple/in-memory deployments. Production composition should use the reliable constructor. */
    public CreateContractUseCase(ContractRepository repository, DomainEventPublisher events) {
        this(repository, events, null, Clock.systemUTC());
    }

    /** The executor's unit of work must share the repository and outbox transaction. */
    public CreateContractUseCase(ContractRepository repository, DomainEventPublisher events,
            IdempotentCommandExecutor idempotentCommands, Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.events = Objects.requireNonNull(events);
        this.idempotentCommands = idempotentCommands;
        this.clock = Objects.requireNonNull(clock);
    }

    public UUID execute(Command command) {
        Objects.requireNonNull(command);
        if (idempotentCommands == null) return create(command);
        return idempotentCommands.execute(command.tenantId(), COMMAND_NAME, command.idempotencyKey(),
                requestHash(command), () -> create(command), UUID::toString, UUID::fromString);
    }

    private UUID create(Command command) {
        if (repository.existsByReference(command.tenantId(), command.reference()))
            throw new IllegalArgumentException("Contract reference already exists");
        Contract contract = Contract.create(command.tenantId(), command.reference(), command.type());
        repository.save(contract);
        events.publish(new ContractCreated(contract.id(), contract.tenantId(), command.actorReference(), clock.instant()));
        return contract.id();
    }

    private static String requestHash(Command command) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            update(digest, command.tenantId());
            update(digest, command.reference());
            update(digest, command.type());
            update(digest, command.actorReference());
            return "sha256:" + HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void update(MessageDigest digest, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        digest.update(bytes);
    }
}
