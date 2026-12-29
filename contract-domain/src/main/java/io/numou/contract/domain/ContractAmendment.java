package io.numou.contract.domain;

import java.time.Instant;
import java.util.*;

public final class ContractAmendment {
 public enum Kind { AMENDMENT, RENEWAL, EXTENSION }
 public enum Status { DRAFT, PROPOSED, ACCEPTED, PENDING_APPROVAL, APPROVED, PENDING_EXECUTION, EXECUTED, REJECTED, WITHDRAWN, CANCELLED }
 public enum ObligationDisposition { UNAFFECTED, VARIED, SUPERSEDED, RELEASED }
 public record ObligationImpact(UUID obligationId, ObligationDisposition disposition, String rationale) {
  public ObligationImpact { Objects.requireNonNull(obligationId); Objects.requireNonNull(disposition); if(rationale==null||rationale.isBlank()) throw new IllegalArgumentException("Impact rationale is required"); }
 }
 private final UUID id; private final String tenantId; private final UUID contractId; private final Kind kind;
 private final int baseRevisionNumber; private final String proposerReference, recipientReference;
 private final Map<String,String> proposedTerms; private final List<String> proposedClauseReferences;
 private final String proposedContentHash; private final Instant createdAt; private final String createdBy;
 private final List<ObligationImpact> obligationImpacts; private Status status=Status.DRAFT;
 private String decisionActor,decisionReason,approvalReference,executionReference,executedBy;
 private Instant decidedAt,executedAt; private long version;

 private ContractAmendment(UUID id,String tenantId,UUID contractId,Kind kind,int baseRevision,String proposer,String recipient,
   Map<String,String> terms,List<String> clauses,String hash,List<ObligationImpact> impacts,Instant createdAt,String createdBy) {
  this.id=Objects.requireNonNull(id); require(tenantId,"Tenant");this.tenantId=tenantId;this.contractId=Objects.requireNonNull(contractId);
  this.kind=Objects.requireNonNull(kind);if(baseRevision<1)throw new IllegalArgumentException("Base revision must be positive");baseRevisionNumber=baseRevision;
  require(proposer,"Proposer");require(recipient,"Recipient");if(proposer.equals(recipient))throw new IllegalArgumentException("Proposer and recipient must differ");
  proposerReference=proposer;recipientReference=recipient;proposedTerms=Map.copyOf(terms==null?Map.of():terms);
  proposedClauseReferences=List.copyOf(clauses==null?List.of():clauses);require(hash,"Proposed content hash");proposedContentHash=hash;
  obligationImpacts=List.copyOf(impacts==null?List.of():impacts);
  if(obligationImpacts.stream().map(ObligationImpact::obligationId).distinct().count()!=obligationImpacts.size())throw new IllegalArgumentException("Duplicate obligation impact");
  this.createdAt=Objects.requireNonNull(createdAt);require(createdBy,"Creator");this.createdBy=createdBy;
 }
 public static ContractAmendment create(String tenant,UUID contract,Kind kind,int baseRevision,String proposer,String recipient,
   Map<String,String> terms,List<String> clauses,String hash,List<ObligationImpact> impacts,Instant now,String actor) {
  return new ContractAmendment(UUID.randomUUID(),tenant,contract,kind,baseRevision,proposer,recipient,terms,clauses,hash,impacts,now,actor);
 }
 public void propose(String actor,Instant now){requireStatus(Status.DRAFT);requireActor(actor,proposerReference);decidedAt=Objects.requireNonNull(now);status=Status.PROPOSED;version++;}
 public void accept(String actor,Instant now){requireStatus(Status.PROPOSED);requireActor(actor,recipientReference);decisionActor=actor;decidedAt=Objects.requireNonNull(now);status=Status.ACCEPTED;version++;}
 public void reject(String actor,String reason,Instant now){requireStatus(Status.PROPOSED);requireActor(actor,recipientReference);decisionReason=require(reason,"Rejection reason");decisionActor=actor;decidedAt=Objects.requireNonNull(now);status=Status.REJECTED;version++;}
 public void withdraw(String actor,Instant now){requireStatus(Status.PROPOSED);requireActor(actor,proposerReference);decisionActor=actor;decidedAt=Objects.requireNonNull(now);status=Status.WITHDRAWN;version++;}
 public void requestApproval(){requireStatus(Status.ACCEPTED);status=Status.PENDING_APPROVAL;version++;}
 public void approve(String approvalRef){requireStatus(Status.PENDING_APPROVAL);approvalReference=require(approvalRef,"Approval reference");status=Status.APPROVED;version++;}
 public void beginExecution(){requireStatus(Status.APPROVED);status=Status.PENDING_EXECUTION;version++;}
 public void execute(String actor,String executionRef,Instant now){requireStatus(Status.PENDING_EXECUTION);executedBy=require(actor,"Executor");executionReference=require(executionRef,"Execution evidence reference");executedAt=Objects.requireNonNull(now);status=Status.EXECUTED;version++;}
 public void cancel(String reason){if(status==Status.EXECUTED||status==Status.CANCELLED||status==Status.REJECTED||status==Status.WITHDRAWN)throw new IllegalStateException("Amendment cannot be cancelled from "+status);decisionReason=require(reason,"Cancellation reason");status=Status.CANCELLED;version++;}
 private void requireStatus(Status expected){if(status!=expected)throw new IllegalStateException("Expected "+expected+" but was "+status);}
 private static void requireActor(String actor,String expected){require(actor,"Actor");if(!expected.equals(actor))throw new IllegalStateException("Actor is not authorized for this action");}
 private static String require(String value,String label){if(value==null||value.isBlank())throw new IllegalArgumentException(label+" is required");return value;}
 public UUID id(){return id;}public String tenantId(){return tenantId;}public UUID contractId(){return contractId;}public Kind kind(){return kind;}
 public int baseRevisionNumber(){return baseRevisionNumber;}public String proposerReference(){return proposerReference;}public String recipientReference(){return recipientReference;}
 public Map<String,String> proposedTerms(){return proposedTerms;}public List<String> proposedClauseReferences(){return proposedClauseReferences;}public String proposedContentHash(){return proposedContentHash;}
 public List<ObligationImpact> obligationImpacts(){return obligationImpacts;}public Status status(){return status;}public Instant createdAt(){return createdAt;}public String createdBy(){return createdBy;}
 public Optional<String> decisionActor(){return Optional.ofNullable(decisionActor);}public Optional<String> decisionReason(){return Optional.ofNullable(decisionReason);}
 public Optional<String> approvalReference(){return Optional.ofNullable(approvalReference);}public Optional<String> executionReference(){return Optional.ofNullable(executionReference);}
 public Optional<String> executedBy(){return Optional.ofNullable(executedBy);}public Optional<Instant> executedAt(){return Optional.ofNullable(executedAt);}public long version(){return version;}
}
