# M1 — Contract foundation

## Scope
Contract identity, tenant scope, contract parties, immutable revision snapshots, lifecycle transition policy, and application ports/use cases.

## Excluded
Negotiation rounds, approval orchestration, signature-provider implementation, obligation fulfillment, amendments, multi-akad composition, Sharia validation, accounting integration, and production persistence adapters.

## Acceptance criteria
- Creation requires tenant and actor context.
- Party roles are contextual to a contract.
- Revisions are immutable and sequential.
- Lifecycle transitions are explicit and invalid transitions are rejected.
- Repository operations are tenant-scoped.
- Domain has no framework/persistence dependencies.
- Production event delivery uses a transactional outbox.
