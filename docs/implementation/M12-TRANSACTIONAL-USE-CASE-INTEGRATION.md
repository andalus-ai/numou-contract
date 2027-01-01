# M12 — Transactional use-case integration

## Goal

Move reliability from adapter-level building blocks into application command execution. A command must persist its aggregate, idempotency receipt, and integration event in one local transaction.

## Delivered vertical slice

- The reliable `CreateContractUseCase` constructor accepts an `IdempotentCommandExecutor` and an injected `Clock`.
- The executor wraps the complete command in the shared `ContractUnitOfWork`; JDBC repository, receipt store, and outbox must use the same `JdbcContractUnitOfWork` instance.
- A successful create stores a stable contract ID result reference. A retry with the same tenant, command name, idempotency key, and canonical request hash returns the original ID without creating another aggregate or event.
- Reusing the key with different business input raises `IdempotencyConflictException`.
- The request hash uses SHA-256 over length-prefixed UTF-8 fields, avoiding ambiguous delimiter-based canonicalization.
- The existing two-argument constructor remains for simple/in-memory compatibility. Production composition must use the reliable constructor and an outbox-backed publisher.

## Composition contract

Construct one `JdbcContractUnitOfWork` for the DataSource and share it across `JdbcVersionedContractRepository`, `JdbcCommandIdempotencyRepository`, and `JdbcDomainEventOutbox`. Supply explicit contract/event codecs and a `DomainEventEnvelopeFactory`; then compose `OutboxBackedDomainEventPublisher`, `IdempotentCommandExecutor`, and the reliable use case.

The outbox append and aggregate insert participate in the executor's transaction. Do not publish directly to Kafka or another broker from the command transaction.

## Boundaries and next increments

This is the first reliable vertical slice, not blanket reliability for every command. Follow-up work must migrate the remaining state-changing use cases (negotiation, approval, execution, obligations, amendments, compliance, closure) to the same transaction/idempotency pattern, with request-specific canonical hashes and stable result references. Add concurrent PostgreSQL retry tests and fault-injection tests before claiming production readiness.
