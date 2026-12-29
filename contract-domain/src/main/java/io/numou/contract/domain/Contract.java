package io.numou.contract.domain;

import java.time.Instant;
import java.util.*;

public final class Contract {
    public enum Status { DRAFT, IN_NEGOTIATION, IN_REVIEW, PENDING_APPROVAL, PENDING_EXECUTION, EXECUTED, ACTIVE, SUSPENDED, EXPIRED, COMPLETED, TERMINATED, CANCELLED, ARCHIVED }
    public enum PartyRole { FIRST_PARTY, SECOND_PARTY, COUNTERPARTY, REPRESENTATIVE, BENEFICIARY, GUARANTOR, WITNESS, AGENT, PRINCIPAL, OTHER }
    public record Party(String reference, PartyRole role, Optional<String> representativeReference, boolean requiresSignature) {
        public Party { if (reference == null || reference.isBlank()) throw new IllegalArgumentException("Party reference is required"); Objects.requireNonNull(role); representativeReference = representativeReference == null ? Optional.empty() : representativeReference; }
    }
    public record Revision(int number, Map<String,String> terms, List<String> clauseReferences, String contentHash, Instant createdAt, String createdBy) {
        public Revision { if (number < 1) throw new IllegalArgumentException("Revision number must be positive"); terms = Map.copyOf(terms == null ? Map.of() : terms); clauseReferences = List.copyOf(clauseReferences == null ? List.of() : clauseReferences); if (contentHash == null || contentHash.isBlank()) throw new IllegalArgumentException("Content hash is required"); Objects.requireNonNull(createdAt); if (createdBy == null || createdBy.isBlank()) throw new IllegalArgumentException("Actor is required"); }
    }
    private static final Map<Status,Set<Status>> TRANSITIONS = Map.ofEntries(
        Map.entry(Status.DRAFT, Set.of(Status.IN_NEGOTIATION,Status.IN_REVIEW,Status.CANCELLED)),
        Map.entry(Status.IN_NEGOTIATION, Set.of(Status.IN_REVIEW,Status.CANCELLED)),
        Map.entry(Status.IN_REVIEW, Set.of(Status.PENDING_APPROVAL,Status.IN_NEGOTIATION,Status.CANCELLED)),
        Map.entry(Status.PENDING_APPROVAL, Set.of(Status.PENDING_EXECUTION,Status.IN_REVIEW,Status.CANCELLED)),
        Map.entry(Status.PENDING_EXECUTION, Set.of(Status.EXECUTED,Status.CANCELLED)),
        Map.entry(Status.EXECUTED, Set.of(Status.ACTIVE,Status.TERMINATED)),
        Map.entry(Status.ACTIVE, Set.of(Status.SUSPENDED,Status.EXPIRED,Status.COMPLETED,Status.TERMINATED)),
        Map.entry(Status.SUSPENDED, Set.of(Status.ACTIVE,Status.TERMINATED)));
    private final UUID id; private final String tenantId; private final String reference; private final String contractType;
    private Status status = Status.DRAFT; private final List<Party> parties = new ArrayList<>(); private final List<Revision> revisions = new ArrayList<>(); private long version;
    private Contract(UUID id,String tenantId,String reference,String contractType) { this.id=Objects.requireNonNull(id); if(tenantId==null||tenantId.isBlank()||reference==null||reference.isBlank()||contractType==null||contractType.isBlank()) throw new IllegalArgumentException("Tenant, reference, and type are required"); this.tenantId=tenantId;this.reference=reference;this.contractType=contractType; }
    public static Contract create(String tenantId,String reference,String contractType) { return new Contract(UUID.randomUUID(),tenantId,reference,contractType); }
    public void registerParty(Party party) { Objects.requireNonNull(party); if(status!=Status.DRAFT&&status!=Status.IN_NEGOTIATION) throw new IllegalStateException("Parties cannot change in current state"); if(parties.stream().anyMatch(p->p.reference().equals(party.reference())&&p.role()==party.role())) throw new IllegalArgumentException("Party already registered with role"); parties.add(party);version++; }
    public Revision addRevision(Map<String,String> terms,List<String> clauses,String hash,String actor,Instant now) { if(status!=Status.DRAFT&&status!=Status.IN_NEGOTIATION&&status!=Status.IN_REVIEW) throw new IllegalStateException("Executed agreements require amendment"); Revision r=new Revision(revisions.size()+1,terms,clauses,hash,now,actor);revisions.add(r);version++;return r; }
    public Revision applyAmendment(int expectedBaseRevision,Map<String,String> terms,List<String> clauses,String hash,String actor,Instant now) {
        if(status!=Status.ACTIVE&&status!=Status.EXECUTED&&status!=Status.SUSPENDED) throw new IllegalStateException("Contract is not eligible for amendment");
        if(revisions.isEmpty()||revisions.get(revisions.size()-1).number()!=expectedBaseRevision) throw new IllegalStateException("Amendment base revision is stale");
        Revision revision=new Revision(revisions.size()+1,terms,clauses,hash,now,actor);revisions.add(revision);version++;return revision;
    }
    public void transitionTo(Status target) { Objects.requireNonNull(target); if(!TRANSITIONS.getOrDefault(status,Set.of()).contains(target)) throw new IllegalStateException("Invalid transition "+status+" -> "+target); if(target==Status.IN_REVIEW&&(parties.size()<2||revisions.isEmpty())) throw new IllegalStateException("Review requires at least two parties and one revision");status=target;version++; }
    public UUID id(){return id;} public String tenantId(){return tenantId;} public String reference(){return reference;} public String contractType(){return contractType;} public Status status(){return status;} public long version(){return version;} public List<Party> parties(){return List.copyOf(parties);} public List<Revision> revisions(){return List.copyOf(revisions);}
}
