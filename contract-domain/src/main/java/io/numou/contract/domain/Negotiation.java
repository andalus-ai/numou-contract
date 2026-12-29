package io.numou.contract.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class Negotiation {
    public enum Status { OPEN, ACCEPTED, REJECTED, WITHDRAWN }
    public enum RoundStatus { OPEN, COUNTERED, ACCEPTED, REJECTED, WITHDRAWN }
    public record Round(int number, int revisionNumber, String proposerPartyReference,
            String recipientPartyReference, String message, Instant proposedAt, RoundStatus status,
            String responseBy, String responseMessage, Instant respondedAt) {
        public Round {
            if (number < 1 || revisionNumber < 1) throw new IllegalArgumentException("Round and revision numbers must be positive");
            requireText(proposerPartyReference, "Proposer"); requireText(recipientPartyReference, "Recipient");
            if (proposerPartyReference.equals(recipientPartyReference)) throw new IllegalArgumentException("A proposal must be addressed to another party");
            message = message == null ? "" : message; Objects.requireNonNull(proposedAt); Objects.requireNonNull(status);
        }
        Round respond(RoundStatus responseStatus, String actor, String message, Instant at) {
            if (status != RoundStatus.OPEN) throw new IllegalStateException("Only an open round can be answered");
            return new Round(number, revisionNumber, proposerPartyReference, recipientPartyReference,
                    this.message, proposedAt, responseStatus, actor, message == null ? "" : message, at);
        }
    }
    private final UUID id; private final String tenantId; private final UUID contractId;
    private final List<Round> rounds = new ArrayList<>(); private Status status = Status.OPEN; private long version;
    private Negotiation(UUID id, String tenantId, UUID contractId) {
        this.id=Objects.requireNonNull(id); requireText(tenantId,"Tenant"); this.tenantId=tenantId; this.contractId=Objects.requireNonNull(contractId);
    }
    public static Negotiation start(UUID id,String tenantId,UUID contractId,int revisionNumber,
            String proposer,String recipient,String message,Instant now) {
        Negotiation n=new Negotiation(id,tenantId,contractId); n.addProposal(revisionNumber,proposer,recipient,message,now); return n;
    }
    private void addProposal(int revisionNumber,String proposer,String recipient,String message,Instant now) {
        rounds.add(new Round(rounds.size()+1,revisionNumber,proposer,recipient,message,now,RoundStatus.OPEN,null,null,null)); version++;
    }
    public void counterPropose(String actor,int newRevisionNumber,String message,Instant now) {
        Round current=currentRound(); requireOpenRecipient(current,actor);
        if(newRevisionNumber<=current.revisionNumber()) throw new IllegalArgumentException("Counterproposal must reference a newer contract revision");
        rounds.set(rounds.size()-1,current.respond(RoundStatus.COUNTERED,actor,message,now));
        addProposal(newRevisionNumber,actor,current.proposerPartyReference(),message,now);
    }
    public void accept(String actor,String message,Instant now) {
        Round current=currentRound(); requireOpenRecipient(current,actor);
        rounds.set(rounds.size()-1,current.respond(RoundStatus.ACCEPTED,actor,message,now)); status=Status.ACCEPTED; version++;
    }
    public void reject(String actor,String reason,Instant now) {
        Round current=currentRound(); requireOpenRecipient(current,actor); requireText(reason,"Rejection reason");
        rounds.set(rounds.size()-1,current.respond(RoundStatus.REJECTED,actor,reason,now)); status=Status.REJECTED; version++;
    }
    public void withdraw(String actor,String reason,Instant now) {
        Round current=currentRound();
        if(!current.proposerPartyReference().equals(actor)) throw new IllegalStateException("Only the current proposer may withdraw");
        rounds.set(rounds.size()-1,current.respond(RoundStatus.WITHDRAWN,actor,reason,now)); status=Status.WITHDRAWN; version++;
    }
    private Round currentRound() { if(status!=Status.OPEN||rounds.isEmpty()) throw new IllegalStateException("Negotiation is not open"); return rounds.get(rounds.size()-1); }
    private static void requireOpenRecipient(Round round,String actor) { requireText(actor,"Actor"); if(!round.recipientPartyReference().equals(actor)) throw new IllegalStateException("Only the addressed party may respond"); }
    private static void requireText(String value,String label) { if(value==null||value.isBlank()) throw new IllegalArgumentException(label+" reference is required"); }
    public UUID id(){return id;} public String tenantId(){return tenantId;} public UUID contractId(){return contractId;}
    public Status status(){return status;} public long version(){return version;} public List<Round> rounds(){return List.copyOf(rounds);}
}
