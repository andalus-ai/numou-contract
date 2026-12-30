# M10 — PostgreSQL persistence adapter

## Delivered

- Added the `contract-persistence-jdbc` hexagonal outbound adapter module.
- Added a shared JDBC unit of work with transaction-local tenant binding.
- Added tenant-scoped contract snapshot persistence and optimistic version updates.
- Added durable command receipts, transactional outbox append, leased claims,
  expired-lease recovery, fenced publish/retry acknowledgements and inbox deduplication.
- Added Flyway migration with uniqueness constraints, delivery index and forced RLS.
- Added PostgreSQL 16 Testcontainers integration coverage for receipt persistence,
  tenant scope, inbox deduplication and outbox lease fencing.

## Explicit remaining gates

- Snapshot and payload codec implementations are supplied by the composition layer;
  no reflective or Java-native object serialization is introduced.
- No HTTP/API runtime, broker client, dead-letter operator workflow, retry policy,
  scheduler, metrics or tracing integration is included.
- Deployment must configure a non-owner runtime database role without BYPASSRLS.
- The Maven/Testcontainers suite must pass in CI before treating this adapter as
  production-ready.
