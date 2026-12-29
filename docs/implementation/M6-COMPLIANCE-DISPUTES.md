# M6 — Contract compliance and disputes

## Scope

M6 adds a neutral case lifecycle for contractual compliance reviews, breaches, non-compliance and disputes. A case is anchored to a tenant, contract and immutable source revision; it may optionally reference an M4 obligation.

The case records:
- concern classification and severity;
- evidence references (never document bytes);
- issued notices, recipient, response deadline and delivery reference;
- responses and response evidence;
- remediation-plan references;
- resolution outcome/reference and closure reference;
- append-only domain audit entries and optimistic version counter.

## Lifecycle

`OPEN -> NOTICE_ISSUED -> RESPONSE_RECEIVED -> REMEDIATION_IN_PROGRESS -> RESOLVED -> CLOSED`

Some steps may be skipped where the case facts allow it: remediation can begin from OPEN or NOTICE_ISSUED, and resolution can occur from any non-terminal state. A response requires a prior notice. Resolved and closed cases are terminal.

## Ownership boundaries

- `numou-contract` owns the contractual case record, notice/response tracking, dispute status and resolution references.
- `numou-document` owns document bytes, versions and evidence storage. M6 stores references only.
- Legal counsel, courts, arbitration and mediation providers remain external; a recorded outcome is not a legal adjudication.
- Remediation execution belongs to the relevant project, workflow or operations module; this module stores a plan reference only.
- Financial settlement and accounting entries remain in `numou-finance`; M6 stores settlement/resolution references only.
- M6 does not define Sharia permissibility, partnership economics or governance authority. Those remain in their owning modules.

## Production requirements

Persistence must enforce tenant-scoped reads, unique evidence-reference constraints where appropriate, optimistic concurrency on `version`, and atomic case changes plus transactional outbox publication. Application authorization must validate actor authority and notice recipients. Delivery, deadline scheduling, escalation policy and retention are adapter concerns. The in-memory domain model is not a substitute for durable audit storage.

## Validation

Domain tests cover lifecycle ordering, evidence uniqueness, audit history and terminal-state protection. Run `mvn verify` on JDK 21; this increment has not been executed in the implementation environment.
