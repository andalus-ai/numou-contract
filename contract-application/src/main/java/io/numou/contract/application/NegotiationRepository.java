package io.numou.contract.application;
import io.numou.contract.domain.Negotiation;
import java.util.Optional;
import java.util.UUID;
public interface NegotiationRepository { Optional<Negotiation> findById(String tenantId,UUID negotiationId); void save(Negotiation negotiation); }
