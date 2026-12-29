package io.numou.contract.domain;
import java.time.Instant;
import java.util.*;
public final class ContractObligation {
 public enum Status { PENDING, READY, IN_PROGRESS, PARTIALLY_FULFILLED, FULFILLED, OVERDUE, DISPUTED, WAIVED }
 public record FulfilmentEvidence(String reference,String actorReference,String note,Instant recordedAt) {
  public FulfilmentEvidence { require(reference,"Evidence reference"); require(actorReference,"Actor reference"); note=note==null?"":note; Objects.requireNonNull(recordedAt); }
 }
 private final UUID id; private final String tenantId; private final UUID contractId; private final int sourceRevisionNumber;
 private final String title,description,responsiblePartyReference,createdBy; private final Instant dueAt,createdAt;
 private final List<FulfilmentEvidence> evidence=new ArrayList<>(); private Status status=Status.PENDING,statusBeforeDispute;
 private String disputeReason,waiverReason; private long version;
 private ContractObligation(UUID id,String tenantId,UUID contractId,int revision,String title,String description,String party,Instant due,Instant created,String actor) {
  this.id=Objects.requireNonNull(id); require(tenantId,"Tenant"); this.tenantId=tenantId; this.contractId=Objects.requireNonNull(contractId);
  if(revision<1) throw new IllegalArgumentException("Source revision must be positive"); sourceRevisionNumber=revision;
  require(title,"Title"); this.title=title; this.description=description==null?"":description; require(party,"Responsible party"); responsiblePartyReference=party;
  dueAt=due; createdAt=Objects.requireNonNull(created); require(actor,"Creator"); createdBy=actor;
 }
 public static ContractObligation create(String tenant,UUID contract,int revision,String title,String description,String party,Instant due,Instant created,String actor) {
  return new ContractObligation(UUID.randomUUID(),tenant,contract,revision,title,description,party,due,created,actor);
 }
 public void markReady(){requireStatus(Status.PENDING);status=Status.READY;version++;}
 public void start(){if(status!=Status.PENDING&&status!=Status.READY&&status!=Status.OVERDUE) throw new IllegalStateException("Cannot start from "+status);status=Status.IN_PROGRESS;version++;}
 public void recordFulfilment(FulfilmentEvidence item,boolean complete){
  Objects.requireNonNull(item); if(status!=Status.PENDING&&status!=Status.READY&&status!=Status.IN_PROGRESS&&status!=Status.PARTIALLY_FULFILLED&&status!=Status.OVERDUE) throw new IllegalStateException("Cannot fulfil from "+status);
  if(evidence.stream().anyMatch(e->e.reference().equals(item.reference()))) throw new IllegalArgumentException("Evidence reference already recorded");
  evidence.add(item);status=complete?Status.FULFILLED:Status.PARTIALLY_FULFILLED;version++;
 }
 public void markOverdue(Instant now){
  Objects.requireNonNull(now); if(dueAt==null||dueAt.isAfter(now)) throw new IllegalStateException("Not yet due");
  if(status!=Status.PENDING&&status!=Status.READY&&status!=Status.IN_PROGRESS&&status!=Status.PARTIALLY_FULFILLED) throw new IllegalStateException("Cannot mark overdue from "+status);
  status=Status.OVERDUE;version++;
 }
 public void dispute(String reason){if(status==Status.FULFILLED||status==Status.WAIVED) throw new IllegalStateException("Terminal obligation cannot be disputed");require(reason,"Dispute reason");statusBeforeDispute=status;disputeReason=reason;status=Status.DISPUTED;version++;}
 public void resolveDispute(Instant now){requireStatus(Status.DISPUTED);Objects.requireNonNull(now);status=dueAt!=null&&!dueAt.isAfter(now)&&(statusBeforeDispute==Status.PENDING||statusBeforeDispute==Status.READY||statusBeforeDispute==Status.IN_PROGRESS||statusBeforeDispute==Status.PARTIALLY_FULFILLED)?Status.OVERDUE:statusBeforeDispute;statusBeforeDispute=null;version++;}
 public void waive(String reason){if(status==Status.FULFILLED||status==Status.WAIVED) throw new IllegalStateException("Cannot waive fulfilled or waived obligation");require(reason,"Waiver reason");waiverReason=reason;status=Status.WAIVED;version++;}
 private void requireStatus(Status expected){if(status!=expected) throw new IllegalStateException("Expected "+expected+" but was "+status);}
 private static void require(String value,String label){if(value==null||value.isBlank()) throw new IllegalArgumentException(label+" is required");}
 public UUID id(){return id;} public String tenantId(){return tenantId;} public UUID contractId(){return contractId;} public int sourceRevisionNumber(){return sourceRevisionNumber;}
 public String title(){return title;} public String description(){return description;} public String responsiblePartyReference(){return responsiblePartyReference;}
 public Optional<Instant> dueAt(){return Optional.ofNullable(dueAt);} public Instant createdAt(){return createdAt;} public String createdBy(){return createdBy;}
 public Status status(){return status;} public List<FulfilmentEvidence> evidence(){return List.copyOf(evidence);} public Optional<String> disputeReason(){return Optional.ofNullable(disputeReason);}
 public Optional<String> waiverReason(){return Optional.ofNullable(waiverReason);} public long version(){return version;}
}