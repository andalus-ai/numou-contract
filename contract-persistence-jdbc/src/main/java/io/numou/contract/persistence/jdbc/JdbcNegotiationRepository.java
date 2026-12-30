package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.NegotiationRepository;
import io.numou.contract.domain.Negotiation;
import java.util.Optional;
import java.util.UUID;

public final class JdbcNegotiationRepository extends AbstractJdbcAggregateRepository<Negotiation> implements NegotiationRepository {
    public JdbcNegotiationRepository(JdbcAggregateSnapshotStore store, AggregateSnapshotCodec<Negotiation> codec) {
        super(store, "NEGOTIATION", codec, Negotiation::tenantId, Negotiation::id,
                Negotiation::contractId, Negotiation::version);
    }
}
