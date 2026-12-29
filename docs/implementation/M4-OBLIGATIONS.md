# M4 — Contract obligations and fulfilment
## Scope
M4 adds a tenant-scoped obligation aggregate linked to a contract and immutable source revision. It tracks responsible party, due date, fulfilment progress, evidence references, disputes, overdue state, and reasoned waiver.
## Lifecycle
- PENDING → READY → IN_PROGRESS → PARTIALLY_FULFILLED → FULFILLED.
- PENDING / READY / IN_PROGRESS / PARTIALLY_FULFILLED may become OVERDUE when due.
- OVERDUE may return to IN_PROGRESS and subsequently be fulfilled.
- Any non-terminal state may enter DISPUTED; resolution restores its prior state, or OVERDUE if the due date has passed.
- Any non-fulfilled, non-waived state may be WAIVED with a reason. FULFILLED and WAIVED are terminal.
Partial fulfilment appends evidence; it never erases prior evidence. Duplicate evidence references are rejected per obligation.
## Ownership
numou-contract owns the contractual duty, responsible party reference, due date, fulfilment state, and evidence references. It does not own task execution, project milestones, employee assignments, payment settlement, accounting entries, or document bytes. Integrations link external task/payment/document identifiers rather than reproduce their aggregates.
Obligations reference a source contract revision. Amendments do not silently rewrite existing obligations; explicit amendment/replacement semantics must decide whether duties are superseded, varied, or retained.
## Application and production boundaries
Creation verifies tenant-scoped contract, source revision, and responsible party. All obligation repository reads are tenant-scoped. Domain events are published after repository saves, but the current ports do not guarantee atomic delivery. Production adapters must atomically persist state plus outbox, enforce optimistic concurrency and idempotent commands. A scheduler should query due candidates and invoke overdue transitions; the domain evaluates a supplied instant. Authorization for fulfil, dispute, resolve, and waive must be enforced by application integrations, never inferred from party membership.
Deferred: recurring/dependent obligations, quantity-specific progress, escalation, SLA calendars, dispute case management, amendment supersession workflow, persistence adapters, API transport, and transactional outbox.
