# Contract event integration

## Envelope

Events crossing the module boundary use `DomainEventEnvelope`:
- globally unique `eventId`;
- tenant identity;
- stable, namespaced `eventType`;
- positive `schemaVersion`;
- aggregate type and identifier;
- occurrence timestamp;
- optional correlation and causation identifiers;
- immutable payload map.

Event names and payload schemas are integration contracts, not Java class names. Renaming an internal record must not silently rename a published event. A breaking payload change requires a new schema version (or a new event type where semantics change). Consumers must tolerate additive fields and reject unsupported major schema versions explicitly.

## Publication

Existing use cases continue to depend on `DomainEventPublisher`. Infrastructure wires `OutboxBackedDomainEventPublisher`, an `DomainEventEnvelopeFactory`, and a durable `DomainEventOutbox` implementation.

The factory is the explicit anti-corruption mapping boundary: it assigns stable event names/versions and extracts tenant, aggregate, timestamps, correlation/causation metadata and payload. Unknown event types must fail mapping rather than being serialized using Java class names.

The outbox adapter must append the envelope in the same database transaction as the aggregate mutation. It must enforce unique `eventId`, preserve tenant scope, and publish asynchronously with retry/backoff. Delivery is at-least-once; consumers therefore deduplicate.

## Consumption and idempotency

`DomainEventInbox.recordIfAbsent(tenantId, consumerId, eventId)` is the atomic consumer-side deduplication port. The consumer must claim/process the event and persist its business changes plus inbox receipt in one transaction. A duplicate receipt is acknowledged without repeating side effects. A failed transaction must leave no receipt that suppresses a retry.

The inbox key is tenant + consumer + event ID. Consumer identity is a stable logical subscription name, not an ephemeral process identifier.

## Suggested event catalogue

Initial event types to map explicitly:
- `contract.created.v1`
- `contract.negotiation.started.v1`
- `contract.approval.requested.v1`
- `contract.executed.v1`
- `contract.activated.v1`
- `contract.obligation.created.v1`
- `contract.obligation.fulfilment-recorded.v1`
- `contract.amendment.executed.v1`
- `contract.compliance-case.opened.v1`
- `contract.compliance-case.changed.v1`
- `contract.closed.v1`

The event catalogue is intentionally mapped incrementally. Not every current use-case event is automatically public. Internal events may remain internal until their payload and ownership are reviewed.

## Integration ownership

- `numou-contract` publishes agreement lifecycle facts and references only.
- `numou-syirkah` consumes contract facts and owns partner/economic outcomes.
- `numou-business-closing` consumes relevant agreement closure facts but owns enterprise wind-down.
- `numou-finance` consumes contractual triggers while owning settlement and accounting.
- `numou-document` owns document bytes and versioning; event payloads carry references only.

## Operational requirements

Adapters must provide durable storage, transactional outbox/inbox, retry/dead-letter handling, observability, tenant-aware access controls, retention and replay tooling. Do not claim exactly-once transport delivery: the guarantee is atomic local state + outbox and idempotent at-least-once consumption.
