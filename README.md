# Numou Contract

Neutral Contract Lifecycle Management capability for the Numou ecosystem.

Owns canonical agreements, contract-specific party participation, immutable revisions, contractual terms, lifecycle, and obligation/evidence references. It does not own identity master data, document storage, cryptographic signing, payment execution, accounting journals, partnership economics, governance authority, or Sharia interpretation.

## Modules
- `contract-domain`: framework-neutral model and invariants.
- `contract-application`: use cases and outbound ports.
- `contract-api`: external API boundary.

Requires JDK 21 and Maven. Build with `mvn verify`.
