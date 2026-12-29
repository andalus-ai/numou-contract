# M2 — Contract negotiation

## Scope
M2 adds a negotiation aggregate that records proposal rounds against immutable contract revision numbers. Each round identifies proposer, addressed recipient, message, proposal timestamp, response, and responding party.

Supported actions: start a negotiation for an existing revision; counter-propose using a newer revision; accept or reject the current proposal; withdraw a proposal as its current proposer.

## Invariants
- Both participants must already be parties to the tenant-scoped contract.
- A proposal is addressed to one party; only that recipient may accept, reject, or counter-propose.
- Counterproposals reference a strictly newer revision.
- Each response closes the current round; counterproposal creates a new round and preserves prior history.
- Accepted, rejected, and withdrawn negotiations are terminal.
- Negotiation acceptance is not governance approval, signature execution, or contract activation.

## Persistence and delivery
The aggregate and use cases are persistence-technology agnostic. Production adapters must persist negotiation state with optimistic concurrency and publish events through a transactional outbox in the same transaction. The current event publisher is a port, not a guarantee of transactional delivery.

## Deferred
Multi-recipient negotiation, clause-level comments, deadlines/expiry, delegation, negotiation permissions, and revision diff rendering.
