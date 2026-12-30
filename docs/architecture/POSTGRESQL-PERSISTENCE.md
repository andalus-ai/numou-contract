# PostgreSQL persistence adapter

**Status:** M10 adds the JDBC adapter and initial PostgreSQL schema. Production
composition still requires concrete snapshot/payload codecs, authorization
wiring, a least-privilege database role and delivery monitoring.

## Module boundary

`contract-persistence-jdbc` is an outbound adapter. Domain and application
modules remain independent of JDBC, PostgreSQL and Flyway. It provides a shared
JDBC unit of work, contract snapshot repository, command receipts, outbox and
inbox adapters, and an explicit Flyway migration runner.

## Transaction and tenant rules

All repository operations must execute inside `ContractUnitOfWork.required`.
The first tenant-scoped operation binds the connection using transaction-local
`set_config('app.tenant_id', ..., true)`. A transaction cannot cross tenants.
RLS is enabled and forced on tenant-owned tables; missing scope yields no rows.

Aggregate writes, command receipts and outbox appends share one transaction
when composed over the same `JdbcContractUnitOfWork` instance. Unique
constraints arbitrate idempotency and inbox races. Contract updates use
compare-and-set against the persisted aggregate version.

## Snapshot and payload codecs

The adapter does not use reflection or Java-native object serialization.
Composition supplies `ContractSnapshotCodec` for a versioned validated contract
snapshot format and `EventPayloadCodec` for JSON-compatible payloads. Decoders
must reject unsupported schema versions and malformed data.

## Outbox delivery

Claims use `FOR UPDATE SKIP LOCKED` and assign a fresh lease token. Both worker
identity and token are required for publish/retry acknowledgement, fencing stale
claims even if a worker identifier is reused. Delivery is at-least-once: a
crash after broker acknowledgement but before database acknowledgement can
redeliver. Consumers use the stable event ID with the inbox primary key in the
same local transaction as their side effects.

## Operational requirements

Run Flyway with a migration role separate from runtime. Runtime roles must not
own tenant tables or have `BYPASSRLS`; never use session-scoped tenant settings
with pooled connections. Dead-letter handling, bounded retry policy, metrics,
tracing, broker integration and authorization composition remain production
gates. This increment does not claim production readiness.
