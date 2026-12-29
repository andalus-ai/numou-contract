# ADR-002: Immutable revisions

- Status: Accepted
- Date: 2026-12-29

A revision is an immutable snapshot with a monotonically increasing number within its contract. Changes create a new revision. Changes to executed agreements use an amendment workflow. Document versions are referenced; document bytes are not stored here. Persistence must enforce unique (contract_id, revision_number).
