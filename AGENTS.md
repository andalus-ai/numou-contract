# Repository guidance

Read relevant documents in `docs/` before changing code. Reuse existing Numou contracts and keep ownership explicit.

- `contract-domain` must remain framework-, transport-, persistence-, and messaging-agnostic.
- Dependencies point inward; domain must never depend on adapters.
- Tenant-scope every repository operation and enforce authorization at application boundaries.
- Executed revision content is immutable; later changes use amendments.
- Use versioned events, idempotent commands, transactional outbox/inbox, and optimistic concurrency.
- Do not duplicate identity, documents, signatures, finance, partnership economics, governance, or Sharia policy capabilities.
- Keep this file concise; put architecture and testing detail in modular docs.
- Run `mvn verify` from the repository root before submitting changes.
