# M11 — Contract child aggregate persistence

## Delivered

- Added a shared tenant-scoped snapshot store for negotiation, approval workflow,
  execution, obligations, amendments, compliance cases and closure aggregates.
- Added typed JDBC repository adapters implementing the existing application ports.
- Added explicit schema-versioned codecs; serialization remains a composition concern
  and no Java-native serialization or reflection is used.
- Added PostgreSQL migration with aggregate identity, contract ownership, optimistic
  version, schema version, lookup index and forced tenant row-level security.
- All repository operations reuse the M10 JDBC unit of work, so aggregate updates,
  command receipts and event outbox appends can commit atomically.
- Added PostgreSQL Testcontainers tests for snapshot reload, optimistic version
  enforcement and tenant isolation using a non-owner runtime role.

## Concurrency and consistency

- A row is locked before deciding insert versus update.
- Updates require exactly the next aggregate version and retain a compare-and-set
  predicate as a second concurrency guard.
- Aggregate rows are keyed by tenant, aggregate type and aggregate ID. Multiple
  aggregate instances may belong to one contract; the contract lookup is indexed
  and the execution repository explicitly rejects ambiguous matches.
- Decoders must verify schema version and reject malformed snapshots. Repository
  reads verify the decoded tenant and aggregate identity.

## Production gates

- Composition must supply a tested codec for each aggregate type.
- Application services must wrap multi-repository operations in the shared
  `ContractUnitOfWork` and publish events through the transactional outbox.
- Migration and runtime roles must remain separate; runtime roles must not own
  protected tables or have `BYPASSRLS`.
- Run the full Maven/Testcontainers suite before merge. This increment does not
  claim production readiness.
