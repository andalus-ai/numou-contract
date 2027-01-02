package io.numou.contract.application;

import io.numou.contract.domain.Contract;
import io.numou.contract.domain.Negotiation;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

public final class StartNegotiationUseCase {
    public record Command(String tenantId, UUID contractId, int revisionNumber,
            String proposerPartyReference, String recipientPartyReference, String message,
            String idempotencyKey) {
        /** Compatibility for simple/in-memory callers; reliable composition requires an idempotency key. */
        public Command(String tenantId, UUID contractId, int revisionNumber,
                String proposerPartyReference, String recipientPartyReference, String message) {
            this(tenantId, contractId, revisionNumber, proposerPartyReference, recipientPartyReference, message, null);
        }
    }

    public record NegotiationStarted(UUID negotiationId, UUID contractId, String tenantId,
            int revisionNumber, String proposerPartyReference, String recipientPartyReference) {}

    private static final String COMMAND_NAME = "contract.negotiation.start";
    private final ContractRepository contracts;
    private final NegotiationRepository negotiations;
    private final DomainEventPublisher events;
    private final IdempotentCommandExecutor idempotentCommands;
    private final Clock clock;

    public StartNegotiationUseCase(ContractRepository contracts, NegotiationRepository negotiations,
            DomainEventPublisher events, Clock clock) {
        this(contracts, negotiations, events, null, clock);
    }

    /** Reliable composition: all repositories and the outbox publisher must share the executor's unit of work. */
    public StartNegotiationUseCase(ContractRepository contracts, NegotiationRepository negotiations,
            DomainEventPublisher events, IdempotentCommandExecutor idempotentCommands, Clock clock) {
        this.contracts = Objects.requireNonNull(contracts);
        this.negotiations = Objects.requireNonNull(negotiations);
        this.events = Objects.requireNonNull(events);
        this.idempotentCommands = idempotentCommands;
        this.clock = Objects.requireNonNull(clock);
    }

    public UUID execute(Command command) {
        Objects.requireNonNull(command);
        if (idempotentCommands == null) return start(command);
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank())
            throw new IllegalArgumentException("Idempotency key is required for reliable negotiation start");
        return idempotentCommands.execute(command.tenantId(), COMMAND_NAME, command.idempotencyKey(),
                requestHash(command), () -> start(command), UUID::toString, UUID::fromString);
    }

    private UUID start(Command command) {
        Contract contract = contracts.findById(command.tenantId(), command.contractId())
                .orElseThrow(() -> new IllegalArgumentException("Contract not found in tenant scope"));
        if (contract.status() != Contract.Status.DRAFT && contract.status() != Contract.Status.IN_NEGOTIATION)
            throw new IllegalStateException("Contract is not available for negotiation");
        if (contract.parties().stream().noneMatch(p -> p.reference().equals(command.proposerPartyReference()))
                || contract.parties().stream().noneMatch(p -> p.reference().equals(command.recipientPartyReference())))
            throw new IllegalArgumentException("Both participants must be registered contract parties");
        if (command.proposerPartyReference().equals(command.recipientPartyReference()))
            throw new IllegalArgumentException("Negotiation requires distinct parties");
        if (contract.revisions().stream().noneMatch(r -> r.number() == command.revisionNumber()))
            throw new IllegalArgumentException("Revision does not belong to contract");

        UUID id = UUID.randomUUID();
        Negotiation negotiation = Negotiation.start(id, command.tenantId(), command.contractId(),
                command.revisionNumber(), command.proposerPartyReference(), command.recipientPartyReference(),
                command.message(), clock.instant());
        if (contract.status() == Contract.Status.DRAFT) contract.transitionTo(Contract.Status.IN_NEGOTIATION);
        contracts.save(contract);
        negotiations.save(negotiation);
        events.publish(new NegotiationStarted(id, command.contractId(), command.tenantId(),
                command.revisionNumber(), command.proposerPartyReference(), command.recipientPartyReference()));
        return id;
    }

    private static String requestHash(Command command) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            update(digest, command.tenantId());
            update(digest, command.contractId().toString());
            update(digest, Integer.toString(command.revisionNumber()));
            update(digest, command.proposerPartyReference());
            update(digest, command.recipientPartyReference());
            update(digest, command.message() == null ? "" : command.message());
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
