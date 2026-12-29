# M3 — Approval and execution

## Scope

M3 adds the contract's approval workflow, handoff to execution, evidence references for signatures, and effective-date activation. It remains a neutral CLM capability.

## Approval

- Approval requirements are explicit, tenant-scoped, and tied to one immutable contract revision.
- Every assigned requirement must be approved before the contract can move to pending execution.
- A rejection requires a reason and returns the contract to review; a new approval workflow is required after changes.
- The application calls `ApprovalAuthorityPolicy` before accepting a decision. An adapter should delegate authority and delegation checks to `numou-governance`; party membership alone is not authority.

## Execution

- Execution is bound to the exact approved revision number and content hash.
- Required signatories are derived from contract parties marked `requiresSignature`.
- `SignatoryAuthorityPolicy` verifies whether the acting identity may sign for the party.
- Signature evidence stores provider and external evidence references; cryptographic signing, identity proofing, certificate validation, and document storage remain owned by their respective providers/capabilities.
- The contract reaches EXECUTED only after all required signatures are recorded. It reaches ACTIVE only when its effective date is reached and activation is explicitly requested.

## Boundaries and production requirements

Approval is not execution; execution is not activation. The workflow does not infer legal validity, Sharia compliance, or governance authority.

The repository and event ports are hexagonal boundaries. Production adapters must persist contract plus workflow/execution state and an outbox record atomically, enforce optimistic concurrency on aggregate versions, and apply tenant predicates to every lookup and write. The current in-memory-free ports do not themselves guarantee transactions or exactly-once event delivery. Signature evidence references must resolve to immutable provider evidence and be retained under the applicable document/retention policy.

## Deferred

Multi-stage quorum/parallel policy expressions, delegated approvals with full mandate snapshots, approval deadlines/escalation, provider-specific signing adapters, webhook verification, API transport, persistence mappings, and transactional outbox implementation.
