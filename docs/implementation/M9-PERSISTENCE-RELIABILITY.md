# M9 — Persistence and transactional reliability

M9 establishes the application-level contracts needed for reliable persistence and messaging without selecting a database or broker.

Included ports and models:
- local transaction boundary via `ContractUnitOfWork`;
- compare-and-set contract persistence via `VersionedContractRepository`;
- typed optimistic-lock failure;
- tenant-scoped command receipts with request-hash conflict detection;
- durable idempotency repository contract;
- leased outbox delivery contract;
- tests for immutable receipt transitions and key-reuse conflicts.

The adapter must atomically persist aggregate changes, command receipt and outbox event. Consumer business effects and inbox receipt must also commit atomically. Outbox delivery is at-least-once; inbox deduplication provides idempotent processing.

No SQL schema, ORM, broker client or production adapter is included because the repository does not currently establish a persistence/broker technology choice. Those are separate infrastructure increments and must be backed by real integration tests.
