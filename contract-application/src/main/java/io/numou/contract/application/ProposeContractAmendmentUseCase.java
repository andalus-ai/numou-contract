package io.numou.contract.application;
import io.numou.contract.domain.*;import java.time.Clock;import java.util.*;
public final class ProposeContractAmendmentUseCase {
 public record Command(String tenantId,UUID contractId,ContractAmendment.Kind kind,int baseRevisionNumber,String proposerReference,String recipientReference,Map<String,String> proposedTerms,List<String> proposedClauseReferences,String proposedContentHash,List<ContractAmendment.ObligationImpact> obligationImpacts){}
 public record ContractAmendmentProposed(String tenantId,UUID contractId,UUID amendmentId,int baseRevisionNumber,ContractAmendment.Kind kind){}
 private final ContractRepository contracts;private final ContractAmendmentRepository amendments;private final DomainEventPublisher events;private final Clock clock;
 public ProposeContractAmendmentUseCase(ContractRepository c,ContractAmendmentRepository a,DomainEventPublisher e,Clock clock){contracts=Objects.requireNonNull(c);amendments=Objects.requireNonNull(a);events=Objects.requireNonNull(e);this.clock=Objects.requireNonNull(clock);}
 public UUID execute(Command cmd){Objects.requireNonNull(cmd);Contract c=contracts.findById(cmd.tenantId(),cmd.contractId()).orElseThrow(()->new IllegalArgumentException("Contract not found in tenant scope"));
  if(c.status()!=Contract.Status.ACTIVE&&c.status()!=Contract.Status.EXECUTED&&c.status()!=Contract.Status.SUSPENDED)throw new IllegalStateException("Only executed, active, or suspended contracts may be amended");
  if(c.revisions().isEmpty()||c.revisions().get(c.revisions().size()-1).number()!=cmd.baseRevisionNumber())throw new IllegalArgumentException("Base revision is not the current contract revision");
  Set<String> parties=new HashSet<>();c.parties().forEach(p->parties.add(p.reference()));if(!parties.contains(cmd.proposerReference())||!parties.contains(cmd.recipientReference()))throw new IllegalArgumentException("Amendment participants must be contract parties");
  ContractAmendment a=ContractAmendment.create(cmd.tenantId(),c.id(),cmd.kind(),cmd.baseRevisionNumber(),cmd.proposerReference(),cmd.recipientReference(),cmd.proposedTerms(),cmd.proposedClauseReferences(),cmd.proposedContentHash(),cmd.obligationImpacts(),clock.instant(),cmd.proposerReference());a.propose(cmd.proposerReference(),clock.instant());amendments.save(a);events.publish(new ContractAmendmentProposed(cmd.tenantId(),c.id(),a.id(),a.baseRevisionNumber(),a.kind()));return a.id();
 }
}
