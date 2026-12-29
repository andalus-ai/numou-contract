package io.numou.contract.application;
import io.numou.contract.domain.*;import java.time.Clock;import java.util.*;
public final class ExecuteContractAmendmentUseCase {
 public record Command(String tenantId,UUID contractId,UUID amendmentId,String actorReference,String approvalReference,String executionEvidenceReference){}
 public record ContractAmendmentExecuted(String tenantId,UUID contractId,UUID amendmentId,int newRevisionNumber,String contentHash){}
 private final ContractRepository contracts;private final ContractAmendmentRepository amendments;private final DomainEventPublisher events;private final Clock clock;
 public ExecuteContractAmendmentUseCase(ContractRepository c,ContractAmendmentRepository a,DomainEventPublisher e,Clock clock){contracts=Objects.requireNonNull(c);amendments=Objects.requireNonNull(a);events=Objects.requireNonNull(e);this.clock=Objects.requireNonNull(clock);}
 public int execute(Command cmd){Objects.requireNonNull(cmd);Contract c=contracts.findById(cmd.tenantId(),cmd.contractId()).orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
  ContractAmendment a=amendments.findById(cmd.tenantId(),cmd.amendmentId()).orElseThrow(()->new IllegalArgumentException("Amendment not found in tenant scope"));
  if(!c.id().equals(a.contractId()))throw new IllegalArgumentException("Amendment belongs to another contract");
  if(a.status()==ContractAmendment.Status.ACCEPTED){a.requestApproval();a.approve(cmd.approvalReference());a.beginExecution();}
  else if(a.status()==ContractAmendment.Status.PENDING_APPROVAL){a.approve(cmd.approvalReference());a.beginExecution();}
  else if(a.status()==ContractAmendment.Status.APPROVED){a.beginExecution();}
  a.execute(cmd.actorReference(),cmd.executionEvidenceReference(),clock.instant());
  Contract.Revision revision=c.applyAmendment(a.baseRevisionNumber(),a.proposedTerms(),a.proposedClauseReferences(),a.proposedContentHash(),cmd.actorReference(),clock.instant());
  contracts.save(c);amendments.save(a);events.publish(new ContractAmendmentExecuted(cmd.tenantId(),c.id(),a.id(),revision.number(),revision.contentHash()));return revision.number();
 }
}
