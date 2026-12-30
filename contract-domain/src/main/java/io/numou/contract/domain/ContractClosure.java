package io.numou.contract.domain;

import java.time.Instant;
import java.util.*;

/** Immutable decision record for expiry, completion, mutual rescission or termination. */
public final class ContractClosure {
    public enum Type { EXPIRY, COMPLETION, MUTUAL_RESCISSION, TERMINATION_FOR_CAUSE, TERMINATION_FOR_CONVENIENCE }
    public enum Status { PROPOSED, APPROVED, EFFECTIVE, REJECTED, WITHDRAWN }
    public enum ObligationDisposition { FULFILLED, WAIVED, TRANSFERRED, REMAINS_OUTSTANDING, DISPUTED }
    public record ObligationResolution(UUID obligationId, ObligationDisposition disposition, String reference, String rationale) {
        public ObligationResolution {
            Objects.requireNonNull(obligationId); Objects.requireNonNull(disposition);
            require(reference, "Disposition reference"); rationale = rationale == null ? "" : rationale;
        }
    }
    private final UUID id;
    private final String tenantId;
    private final UUID contractId;
    private final int sourceRevisionNumber;
    private final Type type;
    private final String reason;
    private final String initiatedBy;
    private final Instant proposedAt;
    private final Instant intendedEffectiveAt;
    private final List<ObligationResolution> obligations;
    private final List<String> evidenceReferences;
    private Status status = Status.PROPOSED;
    private String approvalReference;
    private String approvalActor;
    private Instant approvedAt;
    private String finalSettlementReference;
    private String closureStatementReference;
    private Instant effectiveAt;
    private long version;

    private ContractClosure(UUID id, String tenant, UUID contract, int revision, Type type, String reason,
            String actor, Instant proposedAt, Instant effectiveAt, List<ObligationResolution> obligations,
            List<String> evidence) {
        this.id = Objects.requireNonNull(id); require(tenant, "Tenant"); tenantId = tenant;
        contractId = Objects.requireNonNull(contract);
        if (revision < 1) throw new IllegalArgumentException("Source revision must be positive");
        sourceRevisionNumber = revision; this.type = Objects.requireNonNull(type);
        this.reason = require(reason, "Closure reason"); initiatedBy = require(actor, "Initiator");
        this.proposedAt = Objects.requireNonNull(proposedAt); intendedEffectiveAt = Objects.requireNonNull(effectiveAt);
        if (effectiveAt.isBefore(proposedAt)) throw new IllegalArgumentException("Effective date precedes proposal");
        this.obligations = List.copyOf(obligations == null ? List.of() : obligations);
        Set<UUID> ids = new HashSet<>();
        for (ObligationResolution item : this.obligations)
            if (!ids.add(item.obligationId())) throw new IllegalArgumentException("Duplicate obligation resolution");
        this.evidenceReferences = uniqueReferences(evidence);
    }
    public static ContractClosure propose(String tenant, UUID contract, int revision, Type type, String reason,
            String actor, Instant proposedAt, Instant intendedEffectiveAt,
            List<ObligationResolution> obligations, List<String> evidence) {
        return new ContractClosure(UUID.randomUUID(), tenant, contract, revision, type, reason, actor,
                proposedAt, intendedEffectiveAt, obligations, evidence);
    }
    public void approve(String actor, String approvalRef, Instant at) {
        requireStatus(Status.PROPOSED); approvalActor = require(actor, "Approver");
        approvalReference = require(approvalRef, "Approval reference"); approvedAt = Objects.requireNonNull(at);
        if (at.isBefore(proposedAt)) throw new IllegalArgumentException("Approval precedes proposal");
        status = Status.APPROVED; version++;
    }
    public void reject(String actor, String reason, Instant at) {
        requireStatus(Status.PROPOSED); require(actor, "Actor"); require(reason, "Rejection reason");
        Objects.requireNonNull(at); status = Status.REJECTED; version++;
    }
    public void withdraw(String actor, String reason, Instant at) {
        requireStatus(Status.PROPOSED); require(actor, "Actor"); require(reason, "Withdrawal reason");
        Objects.requireNonNull(at); status = Status.WITHDRAWN; version++;
    }
    public void makeEffective(Instant at, String settlementRef, String statementRef) {
        requireStatus(Status.APPROVED); Objects.requireNonNull(at);
        if (at.isBefore(intendedEffectiveAt)) throw new IllegalArgumentException("Cannot close before intended effective date");
        finalSettlementReference = optionalReference(settlementRef);
        closureStatementReference = require(statementRef, "Closure statement reference");
        effectiveAt = at; status = Status.EFFECTIVE; version++;
    }
    private void requireStatus(Status expected) {
        if (status != expected) throw new IllegalStateException("Expected " + expected + " but was " + status);
    }
    private static List<String> uniqueReferences(List<String> values) {
        if (values == null) return List.of();
        List<String> copy = new ArrayList<>(); Set<String> seen = new HashSet<>();
        for (String value : values) { String v = require(value, "Evidence reference"); if (!seen.add(v)) throw new IllegalArgumentException("Duplicate evidence reference"); copy.add(v); }
        return List.copyOf(copy);
    }
    private static String optionalReference(String value) { return value == null || value.isBlank() ? null : value; }
    private static String require(String value, String label) { if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required"); return value; }

    public UUID id() { return id; } public String tenantId() { return tenantId; } public UUID contractId() { return contractId; }
    public int sourceRevisionNumber() { return sourceRevisionNumber; } public Type type() { return type; }
    public String reason() { return reason; } public String initiatedBy() { return initiatedBy; }
    public Instant proposedAt() { return proposedAt; } public Instant intendedEffectiveAt() { return intendedEffectiveAt; }
    public List<ObligationResolution> obligations() { return obligations; } public List<String> evidenceReferences() { return evidenceReferences; }
    public Status status() { return status; } public Optional<String> approvalReference() { return Optional.ofNullable(approvalReference); }
    public Optional<String> approvalActor() { return Optional.ofNullable(approvalActor); } public Optional<Instant> approvedAt() { return Optional.ofNullable(approvedAt); }
    public Optional<String> finalSettlementReference() { return Optional.ofNullable(finalSettlementReference); }
    public Optional<String> closureStatementReference() { return Optional.ofNullable(closureStatementReference); }
    public Optional<Instant> effectiveAt() { return Optional.ofNullable(effectiveAt); } public long version() { return version; }
}
