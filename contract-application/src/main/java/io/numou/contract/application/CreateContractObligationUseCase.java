package io.numou.contract.application;
import io.numou.contract.domain.*;
import java.time.*; import java.util.*;
public final class CreateContractObligationUseCase {
 public record Command(String tenantId,UUID contractId,int sourceRevisionNumber,String title,String description,String responsiblePartyReference,Instant dueAt,String actorReference){}
 public record ContractObligationCreated(String tenantId,UUID contractId,UUID obligationId,int sourceRevisionNumber,String responsiblePartyReference){}
 private final ContractRepository contracts; private final ContractObligationRepository obligations; private final DomainEventPublisher events; private final Clock clock;
 public CreateContractObligationUseCase(ContractRepository c,ContractObligationRepository o,DomainEventPublisher e,Clock clock){contracts=Objects.requireNonNull(c);obligations=Objects.requireNonNull(o);events=Objects.requireNonNull(e);this.clock=Objects.requireNonNull(clock);}
 public UUID execute(Command cmd){
  Objects.requireNonNull(cmd); Contract c=contracts.findById(cmd.tenantId(),cmd.contractId()).orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
  if(c.status()==Contract.Status.CANCELLED||c.status()==Contract.Status.ARCHIVED) throw new IllegalStateException("Cannot add obligation to cancelled or archived contract");
  if(c.revisions().stream().noneMatch(r->r.number()==cmd.sourceRevisionNumber())) throw new IllegalArgumentException("Source revision does not belong to contract");
  if(c.parties().stream().noneMatch(p->p.reference().equals(cmd.responsiblePartyReference()))) throw new IllegalArgumentException("Responsible party is not a contract party");
  ContractObligation o=ContractObligation.create(cmd.tenantId(),c.id(),cmd.sourceRevisionNumber(),cmd.title(),cmd.description(),cmd.responsiblePartyReference(),cmd.dueAt(),clock.instant(),cmd.actorReference());
  obligations.save(o);events.publish(new ContractObligationCreated(cmd.tenantId(),c.id(),o.id(),cmd.sourceRevisionNumber(),cmd.responsiblePartyReference()));return o.id();
 }
}