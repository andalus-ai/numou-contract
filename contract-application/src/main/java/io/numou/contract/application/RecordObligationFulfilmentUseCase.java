package io.numou.contract.application;
import io.numou.contract.domain.ContractObligation; import java.time.Clock; import java.util.*;
public final class RecordObligationFulfilmentUseCase {
 public record Command(String tenantId,UUID obligationId,String actorReference,String evidenceReference,String note,boolean complete){}
 public record ObligationFulfilmentRecorded(String tenantId,UUID contractId,UUID obligationId,String evidenceReference,ContractObligation.Status status){}
 private final ContractObligationRepository obligations;private final DomainEventPublisher events;private final Clock clock;
 public RecordObligationFulfilmentUseCase(ContractObligationRepository o,DomainEventPublisher e,Clock c){obligations=Objects.requireNonNull(o);events=Objects.requireNonNull(e);clock=Objects.requireNonNull(c);}
 public void execute(Command cmd){Objects.requireNonNull(cmd);ContractObligation o=obligations.findById(cmd.tenantId(),cmd.obligationId()).orElseThrow(()->new IllegalArgumentException("Obligation not found in tenant scope"));
  o.recordFulfilment(new ContractObligation.FulfilmentEvidence(cmd.evidenceReference(),cmd.actorReference(),cmd.note(),clock.instant()),cmd.complete());obligations.save(o);events.publish(new ObligationFulfilmentRecorded(cmd.tenantId(),o.contractId(),o.id(),cmd.evidenceReference(),o.status()));}
}