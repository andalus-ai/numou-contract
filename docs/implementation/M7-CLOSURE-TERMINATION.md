# M7 — Contract closure and termination

## Scope

M7 records the contractual decision and effective transition for expiry, completion, mutual rescission, termination for cause and termination for convenience. The closure record is separate from the contract aggregate so the decision, approval, effective date and supporting references remain inspectable.

It captures:
- tenant, contract and immutable source-revision linkage;
- closure type, reason, initiator and intended effective date;
- per-obligation disposition references (fulfilled, waived, transferred, remains outstanding or disputed);
- supporting evidence references;
- approval actor/reference and timestamp;
- optional final settlement reference and required closure-statement reference.

## Lifecycle and contract status

A closure moves through PROPOSED, APPROVED and EFFECTIVE, or ends as REJECTED/WITHDRAWN. Finalization maps EXPIRY to EXPIRED, COMPLETION to COMPLETED, and rescission/termination to TERMINATED. The underlying contract transition rules remain authoritative.

The application use case records the approval and effective closure, then persists the closure and contract and publishes a domain event. Production adapters must make these writes and the outbox event one transaction.

## Ownership boundaries

- `numou-contract` owns contractual closure decisions and the resulting contract lifecycle state.
- `numou-business-closing` owns enterprise/business wind-down, not the closure of an individual agreement.
- `numou-syirkah` owns partnership exit, partner capital/profit-loss settlement and dissolution rules; contract closure only references relevant outcomes.
- `numou-finance` owns receivables, payables, final settlement execution and accounting entries. M7 stores references only.
- `numou-document` owns closure-statement bytes and versioning. M7 stores its reference.
- Legal notice service, cure-period calendars, approval authority and obligation execution remain external integrations.

## Production requirements

Enforce tenant-scoped reads, authorization for initiators/approvers, optimistic concurrency and an atomic transaction spanning contract state, closure state and outbox. Validate obligation disposition references against the owning obligation service and prevent duplicate active closure proposals. This increment does not yet implement a deadline scheduler, a full cure-period engine, or automatic reconciliation of outstanding obligations.

## Validation

Tests cover proposal/approval/effective separation, intended effective date and duplicate obligation disposition. Run `mvn verify` on JDK 21; this increment has not been executed in the implementation environment.
