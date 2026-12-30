# Numou Contract

Neutral Contract Lifecycle Management capability for the Numou ecosystem.

Owns canonical agreements, contract-specific party participation, immutable revisions, contractual terms, lifecycle, negotiation, approval, execution evidence references, obligations, amendments, compliance, disputes and contractual closure. It does not own identity master data, document storage, cryptographic signing, payment execution, accounting journals, partnership economics, governance authority, or Sharia interpretation.

## Modules
- contract-domain: framework-neutral model and invariants.
- contract-application: use cases and outbound ports.
- contract-api: external API boundary.
- contract-persistence-jdbc: PostgreSQL/JDBC outbound adapters and Flyway migrations.

## Implementation increments
- M1 — Foundation (docs/implementation/M1-FOUNDATION.md)
- M2 — Negotiation (docs/implementation/M2-NEGOTIATION.md)
- M3 — Approval and execution (docs/implementation/M3-APPROVAL-EXECUTION.md)
- M4 — Contract obligations and fulfilment (docs/implementation/M4-OBLIGATIONS.md)
- M5 — Contract amendments and renewals (docs/implementation/M5-AMENDMENTS-RENEWALS.md)
- M6 — Compliance and disputes (docs/implementation/M6-COMPLIANCE-DISPUTES.md)
- M7 — Closure and termination (docs/implementation/M7-CLOSURE-TERMINATION.md)
- M8 — Versioned event integration (docs/architecture/EVENT-INTEGRATION.md)
- M9 — Persistence and transactional reliability (docs/implementation/M9-PERSISTENCE-RELIABILITY.md)
- M10 — PostgreSQL persistence adapter (docs/implementation/M10-POSTGRESQL-PERSISTENCE.md)

Requires JDK 21 and Maven. Build with mvn verify.