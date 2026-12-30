package io.numou.contract.application;

import java.util.Optional;

/**
 * Durable tenant-scoped command receipt store. insertIfAbsent must be atomic
 * under a unique key of tenantId + commandName + idempotencyKey.
 */
public interface CommandIdempotencyRepository {
    Optional<CommandReceipt> find(String tenantId, String commandName, String idempotencyKey);
    boolean insertIfAbsent(CommandReceipt receipt);
    void replace(CommandReceipt receipt);
}
