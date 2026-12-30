# Persistence and transactional reliability

## Transaction boundary

Application services use `ContractUnitOfWork.required` as the local transaction boundary. A command that changes an aggregate and emits an integration event must commit all of the following atomically:
1. aggregate state and aggregate version;
2. command idempotency receipt/result reference;
3. outbox envelope.

The transaction adapter must roll back all three on failure. The unit of work is local to one persistence resource; it is not a distributed transaction coordinator.

## Optimistic concurrency

Adapters implement `VersionedContractRepository` for contract writes. `insert` creates a new aggregate. `update` performs compare-and-set against the persisted version supplied by the caller and throws `OptimisticLockingException` when no row matches. A database implementation should use a conditional update such as `WHERE tenant_id = ? AND id = ? AND version = ?`, incrementing the version in the same statement.

The persisted version is the version observed when the aggregate was loaded, not the already-mutated in-memory version. Adapters must never silently overwrite a newer version. The same pattern is required for other mutable aggregates before their production adapters are considered concurrency-safe.

All aggregate reads and writes are tenant-scoped. Tenant identity must be part of unique keys and conditional updates, not merely an application-side filter.

## Command idempotency

The durable key is `tenantId + commandName + idempotencyKey`. The receipt also stores a canonical request hash. Reusing a key with a different request hash is a conflict, not a replay.

The adapter must implement `insertIfAbsent` atomically. Concurrent requests using the same key must observe one winner; losers load the receipt and either replay its completed result, report that processing is in progress, or apply the documented retry policy to a failed receipt. The application must not execute the business command twice.

Receipts store stable result references and stable failure codes, not arbitrary Java objects, stack traces or sensitive request bodies. Define retention and expiry by command class and legal/audit requirements; never expire a receipt while its retry window is still valid.

## Outbox dispatch

`DomainEventOutbox.append` participates in the aggregate transaction. A dispatcher claims pending records with a bounded lease, publishes outside the database transaction, and then marks success or schedules retry. Claims must be atomic across workers. A worker may crash after broker publication but before marking success; redelivery is expected and consumers must deduplicate by event ID.

Adapters must enforce event ID uniqueness and tenant consistency. Use bounded batches, lease expiry, exponential backoff with jitter, attempt limits and dead-letter/reconciliation operations. Do not hold database locks while waiting on a broker.

## Inbox consumption

`DomainEventInbox.recordIfAbsent` must be an atomic insert under `tenantId + consumerId + eventId`. The consumer's domain changes and inbox receipt must share one local transaction. A duplicate receipt is acknowledged without repeating side effects. Failed processing must roll back both the side effects and receipt.

## Database and broker neutrality

This increment defines application ports and reliability contracts only. PostgreSQL/JPA, MongoDB, Kafka, AMQP, cloud queues and other technologies belong in separately selected adapters. A future adapter increment must include migrations, tenant-isolation tests, concurrent-writer tests, crash/retry tests and real integration tests against the selected infrastructure.
