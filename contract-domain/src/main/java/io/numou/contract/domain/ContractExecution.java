package io.numou.contract.domain;

import java.time.Instant;
import java.util.*;

public final class ContractExecution {
    public record SignatureEvidence(String partyReference, String actorReference, String provider,
                                    String externalEvidenceReference, String revisionHash, Instant signedAt) {
        public SignatureEvidence {
            if (partyReference == null || partyReference.isBlank() || actorReference == null || actorReference.isBlank()
                || provider == null || provider.isBlank() || externalEvidenceReference == null || externalEvidenceReference.isBlank()
                || revisionHash == null || revisionHash.isBlank()) throw new IllegalArgumentException("Signature evidence fields are required");
            Objects.requireNonNull(signedAt);
        }
    }
    private final UUID id;
    private final String tenantId;
    private final UUID contractId;
    private final int revisionNumber;
    private final String revisionHash;
    private final Instant effectiveAt;
    private final Set<String> requiredSignatories;
    private final Map<String, SignatureEvidence> signatures = new LinkedHashMap<>();
    private long version;

    private ContractExecution(UUID id, String tenantId, UUID contractId, int revisionNumber, String revisionHash,
                              Instant effectiveAt, Set<String> requiredSignatories) {
        this.id = Objects.requireNonNull(id);
        if (tenantId == null || tenantId.isBlank() || revisionHash == null || revisionHash.isBlank())
            throw new IllegalArgumentException("Tenant and revision hash are required");
        this.tenantId = tenantId;
        this.contractId = Objects.requireNonNull(contractId);
        if (revisionNumber < 1) throw new IllegalArgumentException("Revision number must be positive");
        this.revisionNumber = revisionNumber;
        this.revisionHash = revisionHash;
        this.effectiveAt = Objects.requireNonNull(effectiveAt);
        this.requiredSignatories = Set.copyOf(requiredSignatories == null ? Set.of() : requiredSignatories);
        if (this.requiredSignatories.stream().anyMatch(s -> s == null || s.isBlank()))
            throw new IllegalArgumentException("Signatory references must not be blank");
    }
    public static ContractExecution start(String tenantId, UUID contractId, int revisionNumber, String revisionHash,
                                          Instant effectiveAt, Set<String> requiredSignatories) {
        return new ContractExecution(UUID.randomUUID(), tenantId, contractId, revisionNumber, revisionHash, effectiveAt, requiredSignatories);
    }
    public void recordSignature(SignatureEvidence evidence) {
        Objects.requireNonNull(evidence);
        if (!requiredSignatories.contains(evidence.partyReference())) throw new IllegalArgumentException("Party is not a required signatory");
        if (!revisionHash.equals(evidence.revisionHash())) throw new IllegalArgumentException("Signature evidence does not match the execution revision");
        if (signatures.containsKey(evidence.partyReference())) throw new IllegalStateException("Required party has already signed");
        signatures.put(evidence.partyReference(), evidence);
        version++;
    }
    public boolean fullySigned() { return signatures.keySet().containsAll(requiredSignatories); }
    public List<SignatureEvidence> signatures() { return List.copyOf(signatures.values()); }
    public Set<String> requiredSignatories() { return requiredSignatories; }
    public UUID id() { return id; }
    public String tenantId() { return tenantId; }
    public UUID contractId() { return contractId; }
    public int revisionNumber() { return revisionNumber; }
    public String revisionHash() { return revisionHash; }
    public Instant effectiveAt() { return effectiveAt; }
    public long version() { return version; }
}
