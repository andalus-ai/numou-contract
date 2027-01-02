# M12 — Transactional use-case integration

## Goal

Move reliability from adapter-level building blocks into application command execution. A state-changing command must persist its aggregate changes, idempotency receipt, and integration event in one local transaction.

## Reliable vertical slices

### Contract creation

- The reliable `CreateContractUseCase` constructor accepts an `IdempotentCommandExecutor` and an injected `Clock`.
- The executor wraps the complete command in the shared `ContractUnitOfWork`; JDBC repository, receipt store, and outbox must use the same `JdbcContractUnitOfWork` instance.
- A retry with the same tenant, command name, idempotency key, and request hash returns the original contract ID without repeating aggregate or event writes.
- Reusing the key with different business input raises `IdempotencyConflictException`.

### Negotiation start

- The reliable `StartNegotiationUseCase` constructor accepts the same executor; its command carries a tenant-scoped idempotency key.
- Contract transition, negotiation aggregate insert, receipt completion, and outbox append are executed inside the executor's unit of work.
- The result is the stable negotiation ID. Identical retries replay that ID without duplicating the negotiation or event.
- The request hash includes tenant, contract, revision, proposer, recipient, and message using length-prefixed UTF-8 fields.
- The legacy constructor and six-argument command constructor remain for simple/in-memory compatibility. Production composition must use the reliable constructor and provide the idempotency key.

## Composition contract

Construct one `JdbcContractUnitOfWork` for the DataSource and share it across the contract repository, negotiation aggregate repository, command receipt repository, and domain-event outbox. Supply explicit snapshot/event codecs and a `DomainEventEnvelopeFactory`; compose `OutboxBackedDomainEventPublisher`, `IdempotentCommandExecutor`, and the reliable use case.

Do not publish directly to Kafka or another broker from the command transaction.

## Remaining work

This is not blanket reliability for every command. M12 continues by migrating negotiation responses, approval, execution, obligations, amendments, compliance, and closure to the same transaction/idempotency pattern. Add PostgreSQL concurrency and fault-injection tests before claiming production readiness.
