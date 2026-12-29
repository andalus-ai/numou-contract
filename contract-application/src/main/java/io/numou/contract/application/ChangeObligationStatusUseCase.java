package io.numou.contract.application;
import io.numou.contract.domain.ContractObligation;import java.time.Clock;import java.util.*;
public final class ChangeObligationStatusUseCase {
 public enum Action{MARK_READY,START,MARK_OVERDUE,DISPUTE,RESOLVE_DISPUTE,WAIVE}
 public record Command(String tenantId,UUID obligationId,Action action,String reason){}
 public record ObligationStatusChanged(String tenantId,UUID contractId,UUID obligationId,ContractObligation.Status status){}
 private final ContractObligationRepository obligations;private final DomainEventPublisher events;private final Clock clock;
 public ChangeObligationStatusUseCase(ContractObligationRepository o,DomainEventPublisher e,Clock c){obligations=Objects.requireNonNull(o);events=Objects.requireNonNull(e);clock=Objects.requireNonNull(c);}
 public void execute(Command cmd){Objects.requireNonNull(cmd);ContractObligation o=obligations.findById(cmd.tenantId(),cmd.obligationId()).orElseThrow(()->new IllegalArgumentException("Obligation not found in tenant scope"));
  switch(cmd.action()){case MARK_READY->o.markReady();case START->o.start();case MARK_OVERDUE->o.markOverdue(clock.instant());case DISPUTE->o.dispute(cmd.reason());case RESOLVE_DISPUTE->o.resolveDispute(clock.instant());case WAIVE->o.waive(cmd.reason());}
  obligations.save(o);events.publish(new ObligationStatusChanged(cmd.tenantId(),o.contractId(),o.id(),o.status()));}
}