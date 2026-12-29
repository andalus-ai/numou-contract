package io.numou.contract.application;
import io.numou.contract.domain.Contract;
import io.numou.contract.domain.Negotiation;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
public final class StartNegotiationUseCase {
 public record Command(String tenantId,UUID contractId,int revisionNumber,String proposerPartyReference,String recipientPartyReference,String message) {}
 public record NegotiationStarted(UUID negotiationId,UUID contractId,String tenantId,int revisionNumber,String proposerPartyReference,String recipientPartyReference) {}
 private final ContractRepository contracts; private final NegotiationRepository negotiations; private final DomainEventPublisher events; private final Clock clock;
 public StartNegotiationUseCase(ContractRepository contracts,NegotiationRepository negotiations,DomainEventPublisher events,Clock clock){this.contracts=Objects.requireNonNull(contracts);this.negotiations=Objects.requireNonNull(negotiations);this.events=Objects.requireNonNull(events);this.clock=Objects.requireNonNull(clock);}
 public UUID execute(Command command){
  Objects.requireNonNull(command);
  Contract contract=contracts.findById(command.tenantId(),command.contractId()).orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
  if(contract.status()!=Contract.Status.DRAFT&&contract.status()!=Contract.Status.IN_NEGOTIATION)throw new IllegalStateException("Contract is not available for negotiation");
  if(contract.parties().stream().noneMatch(p->p.reference().equals(command.proposerPartyReference()))||contract.parties().stream().noneMatch(p->p.reference().equals(command.recipientPartyReference())))throw new IllegalArgumentException("Both participants must be registered contract parties");
  if(command.proposerPartyReference().equals(command.recipientPartyReference()))throw new IllegalArgumentException("Negotiation requires distinct parties");
  if(contract.revisions().stream().noneMatch(r->r.number()==command.revisionNumber()))throw new IllegalArgumentException("Revision does not belong to contract");
  UUID id=UUID.randomUUID();
  Negotiation n=Negotiation.start(id,command.tenantId(),command.contractId(),command.revisionNumber(),command.proposerPartyReference(),command.recipientPartyReference(),command.message(),clock.instant());
  if(contract.status()==Contract.Status.DRAFT)contract.transitionTo(Contract.Status.IN_NEGOTIATION);
  contracts.save(contract);
  negotiations.save(n);
  events.publish(new NegotiationStarted(id,command.contractId(),command.tenantId(),command.revisionNumber(),command.proposerPartyReference(),command.recipientPartyReference()));
  return id;
 }
}
