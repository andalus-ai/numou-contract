package io.numou.contract.application;
import io.numou.contract.domain.ContractAmendment;import java.time.Clock;import java.util.*;
public final class DecideContractAmendmentUseCase {
 public enum Decision { ACCEPT, REJECT, WITHDRAW }
 public record Command(String tenantId,UUID amendmentId,String actorReference,Decision decision,String reason){}
 public record ContractAmendmentDecided(String tenantId,UUID contractId,UUID amendmentId,ContractAmendment.Status status){}
 private final ContractAmendmentRepository amendments;private final DomainEventPublisher events;private final Clock clock;
 public DecideContractAmendmentUseCase(ContractAmendmentRepository a,DomainEventPublisher e,Clock c){amendments=Objects.requireNonNull(a);events=Objects.requireNonNull(e);clock=Objects.requireNonNull(c);}
 public void execute(Command cmd){Objects.requireNonNull(cmd);ContractAmendment a=amendments.findById(cmd.tenantId(),cmd.amendmentId()).orElseThrow(()->new IllegalArgumentException("Amendment not found in tenant scope"));
  switch(cmd.decision()){case ACCEPT->a.accept(cmd.actorReference(),clock.instant());case REJECT->a.reject(cmd.actorReference(),cmd.reason(),clock.instant());case WITHDRAW->a.withdraw(cmd.actorReference(),clock.instant());}
  amendments.save(a);events.publish(new ContractAmendmentDecided(cmd.tenantId(),a.contractId(),a.id(),a.status()));
 }
}
