package io.numou.contract.application;
import io.numou.contract.domain.Contract;
import io.numou.contract.domain.Negotiation;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
public final class RespondToNegotiationUseCase {
 public enum Action { COUNTER_PROPOSE, ACCEPT, REJECT, WITHDRAW }
 public record Command(String tenantId,UUID negotiationId,String actorPartyReference,Action action,Integer revisionNumber,String message) {}
 public record NegotiationResponded(UUID negotiationId,String tenantId,String action,int roundNumber,String actorPartyReference) {}
 private final ContractRepository contracts; private final NegotiationRepository negotiations; private final DomainEventPublisher events; private final Clock clock;
 public RespondToNegotiationUseCase(ContractRepository contracts,NegotiationRepository negotiations,DomainEventPublisher events,Clock clock){this.contracts=Objects.requireNonNull(contracts);this.negotiations=Objects.requireNonNull(negotiations);this.events=Objects.requireNonNull(events);this.clock=Objects.requireNonNull(clock);}
 public void execute(Command command){
  Objects.requireNonNull(command);
  Negotiation n=negotiations.findById(command.tenantId(),command.negotiationId()).orElseThrow(()->new IllegalArgumentException("Negotiation not found in tenant scope"));
  if(command.action()==Action.COUNTER_PROPOSE){
   if(command.revisionNumber()==null)throw new IllegalArgumentException("Counterproposal revision is required");
   Contract contract=contracts.findById(command.tenantId(),n.contractId()).orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
   if(contract.revisions().stream().noneMatch(r->r.number()==command.revisionNumber()))throw new IllegalArgumentException("Counterproposal revision does not belong to contract");
  }
  switch(Objects.requireNonNull(command.action())){
   case COUNTER_PROPOSE->n.counterPropose(command.actorPartyReference(),command.revisionNumber(),command.message(),clock.instant());
   case ACCEPT->n.accept(command.actorPartyReference(),command.message(),clock.instant());
   case REJECT->n.reject(command.actorPartyReference(),command.message(),clock.instant());
   case WITHDRAW->n.withdraw(command.actorPartyReference(),command.message(),clock.instant());
  }
  negotiations.save(n);
  events.publish(new NegotiationResponded(n.id(),n.tenantId(),command.action().name(),n.rounds().size(),command.actorPartyReference()));
 }
}
