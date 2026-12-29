# M5 — Contract amendments and renewals

## Scope
M5 adds a separately identified amendment aggregate. An amendment references its contract and the exact current base revision, captures proposed terms/clauses and a content hash, and records its kind (amendment, renewal, extension). The original revision is never edited.

## Lifecycle
DRAFT → PROPOSED → ACCEPTED → PENDING_APPROVAL → APPROVED → PENDING_EXECUTION → EXECUTED. A recipient may reject with a reason; the proposer may withdraw before acceptance; a non-executed amendment may be cancelled with a reason. Acceptance is not approval or execution.

## Obligation impact
An amendment may record an explicit disposition for each affected obligation: UNAFFECTED, VARIED, SUPERSEDED, or RELEASED, with rationale. M5 records this impact assessment only; it does not silently mutate obligations. A future integration must coordinate obligation replacement/variation with amendment execution and preserve historical obligations and evidence.

## Revision integrity
Execution applies the amendment only when its base revision is still the latest contract revision. It appends a new immutable revision; prior revisions remain unchanged. A stale amendment must be re-proposed against the latest revision rather than overwriting intervening changes.

## Ownership and controls
numou-contract owns the amendment proposal, revision link, amendment lifecycle, and obligation impact declaration. Governance authority and approval evidence are supplied by governance/signature integrations. This increment stores references and does not perform cryptographic signing. Contractual commercial terms remain neutral; Sharia-specific akad permissibility and interpretation remain outside this module.

## Production requirements and deferred work
Repository reads are tenant-scoped. Production must atomically persist contract revision, amendment state, and outbox event, with optimistic concurrency and idempotency. The current execute use case is a port-level workflow and requires a transactional application boundary in production. Renewal/extension dates are expressed in proposed terms; typed date semantics, automated renewal notices, notice windows, counter-proposals, multi-party negotiation, and obligation supersession execution are deferred. Authorization policies must be enforced by application integrations.
