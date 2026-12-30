package io.numou.contract.application;

import java.time.Clock;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Executes a command once per tenant/name/key and stores a stable result reference.
 * The unit of work must include the command's aggregate and outbox writes.
 */
public final class IdempotentCommandExecutor {
    private final ContractUnitOfWork unitOfWork;
    private final CommandIdempotencyRepository receipts;
    private final Clock clock;

    public IdempotentCommandExecutor(ContractUnitOfWork unitOfWork,
            CommandIdempotencyRepository receipts, Clock clock) {
        this.unitOfWork = Objects.requireNonNull(unitOfWork);
        this.receipts = Objects.requireNonNull(receipts);
        this.clock = Objects.requireNonNull(clock);
    }

    @SuppressWarnings("unchecked")
    public <T> T execute(String tenantId, String commandName, String idempotencyKey,
            String requestHash, Supplier<T> command, Function<T, String> resultReference,
            Function<String, T> resultResolver) {
        Objects.requireNonNull(command); Objects.requireNonNull(resultReference);
        Objects.requireNonNull(resultResolver);
        return (T) unitOfWork.required(() -> {
            var existing = receipts.find(tenantId, commandName, idempotencyKey);
            if (existing.isPresent()) return replay(existing.get(), requestHash, resultResolver);

            var now = clock.instant();
            var receipt = new CommandReceipt(tenantId, commandName, idempotencyKey, requestHash,
                    CommandReceipt.Status.PROCESSING, null, null, now, now);
            if (!receipts.insertIfAbsent(receipt)) {
                var winner = receipts.find(tenantId, commandName, idempotencyKey)
                        .orElseThrow(() -> new IllegalStateException("Idempotency receipt disappeared after conflict"));
                return replay(winner, requestHash, resultResolver);
            }

            T result = command.get();
            String reference = resultReference.apply(result);
            receipts.replace(receipt.complete(reference, clock.instant()));
            return result;
        });
    }

    private static <T> T replay(CommandReceipt receipt, String requestHash,
            Function<String, T> resultResolver) {
        receipt.verifySameRequest(requestHash);
        return switch (receipt.status()) {
            case COMPLETED -> resultResolver.apply(receipt.resultReference().orElseThrow());
            case PROCESSING -> throw new CommandInProgressException(receipt.commandName());
            case FAILED -> throw new IllegalStateException("Previous command attempt failed: "
                    + receipt.failureCode().orElse("UNKNOWN"));
        };
    }
}
