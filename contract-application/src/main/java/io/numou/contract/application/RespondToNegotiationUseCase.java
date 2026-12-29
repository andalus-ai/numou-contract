package io.numou.contract.application;
import io.numou.contract.domain.Negotiation;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
public final class RespondToNegotiationUseCase {
 public enum Action { COUNTER_PROPOSE, ACCEPT, REJECT, WITHDRAW }
 public record Command(String tenantId,UUID negotiationId,String actorPartyReference,Action action,Integer revisionNumber,String message) {}
 public record NegotiationResponded(UUID negotiationId,String tenantId,String action,int roundNumber,String actorPartyReference) {}
 private final NegotiationRepository negotiations; private final DomainEventPublisher events; private final Clock clock;
 public RespondToNegotiationUseCase(NegotiationRepository negotiations,DomainEventPublisher events,Clock clock){this.negotiations=Objects.requireNonNull(negotiations);this.events=Objects.requireNonNull(events);this.clock=Objects.requireNonNull(clock);}
 public void execute(Command command){
  Objects.requireNonNull(command);
  Negotiation n=negotiations.findById(command.tenantId(),command.negotiationId()).orElseThrow(()->new IllegalArgumentException("Negotiation not found in tenant scope"));
  switch(Objects.requireNonNull(command.action())){
   case COUNTER_PROPOSE->{if(command.revisionNumber()==null)throw new IllegalArgumentException("Counterproposal revision is required");n.counterPropose(command.actorPartyReference(),command.revisionNumber(),command.message(),clock.instant());}
   case ACCEPT->n.accept(command.actorPartyReference(),command.message(),clock.instant());
   case REJECT->n.reject(command.actorPartyReference(),command.message(),clock.instant());
   case WITHDRAW->n.withdraw(command.actorPartyReference(),command.message(),clock.instant());
  }
  negotiations.save(n);events.publish(new NegotiationResponded(n.id(),n.tenantId(),command.action().name(),n.rounds().size(),command.actorPartyReference()));
 }
}
