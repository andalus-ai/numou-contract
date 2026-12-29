package io.numou.contract.domain;

import java.time.Instant;
import java.util.*;

public final class ApprovalWorkflow {
    public enum Status { PENDING, APPROVED, REJECTED }
    public record Assignee(String requirementId, String approverPartyReference) {
        public Assignee {
            if (requirementId == null || requirementId.isBlank() || approverPartyReference == null || approverPartyReference.isBlank())
                throw new IllegalArgumentException("Requirement and approver references are required");
        }
    }
    public record Decision(String requirementId, String approverPartyReference, Status status,
                           String comment, Instant decidedAt) {}
    private static final class Requirement {
        private final String id;
        private final String approverPartyReference;
        private Status status = Status.PENDING;
        private String comment;
        private Instant decidedAt;
        private Requirement(Assignee assignee) { id = assignee.requirementId(); approverPartyReference = assignee.approverPartyReference(); }
        private Decision snapshot() { return new Decision(id, approverPartyReference, status, comment, decidedAt); }
    }

    private final UUID id;
    private final String tenantId;
    private final UUID contractId;
    private final int revisionNumber;
    private final Instant effectiveAt;
    private final Instant createdAt;
    private final List<Requirement> requirements;
    private long version;

    private ApprovalWorkflow(UUID id, String tenantId, UUID contractId, int revisionNumber,
                             Instant effectiveAt, Instant createdAt, List<Assignee> assignees) {
        this.id = Objects.requireNonNull(id);
        if (tenantId == null || tenantId.isBlank()) throw new IllegalArgumentException("Tenant is required");
        this.tenantId = tenantId;
        this.contractId = Objects.requireNonNull(contractId);
        if (revisionNumber < 1) throw new IllegalArgumentException("Revision number must be positive");
        this.revisionNumber = revisionNumber;
        this.effectiveAt = Objects.requireNonNull(effectiveAt);
        this.createdAt = Objects.requireNonNull(createdAt);
        if (assignees == null || assignees.isEmpty()) throw new IllegalArgumentException("At least one approval requirement is required");
        Set<String> ids = new HashSet<>();
        for (Assignee a : assignees) if (!ids.add(a.requirementId())) throw new IllegalArgumentException("Duplicate approval requirement");
        this.requirements = new ArrayList<>();
        assignees.forEach(a -> this.requirements.add(new Requirement(a)));
    }

    public static ApprovalWorkflow create(String tenantId, UUID contractId, int revisionNumber,
                                          Instant effectiveAt, List<Assignee> assignees, Instant now) {
        return new ApprovalWorkflow(UUID.randomUUID(), tenantId, contractId, revisionNumber, effectiveAt, now, assignees);
    }

    public void decide(String requirementId, String approverPartyReference, boolean approved,
                       String comment, Instant now) {
        Requirement requirement = requirements.stream().filter(r -> r.id.equals(requirementId)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Approval requirement not found"));
        if (requirement.status != Status.PENDING) throw new IllegalStateException("Approval requirement already decided");
        if (!requirement.approverPartyReference.equals(approverPartyReference))
            throw new IllegalArgumentException("Actor is not the assigned approver party");
        if (!approved && (comment == null || comment.isBlank())) throw new IllegalArgumentException("Rejection reason is required");
        requirement.status = approved ? Status.APPROVED : Status.REJECTED;
        requirement.comment = comment;
        requirement.decidedAt = Objects.requireNonNull(now);
        version++;
    }

    public boolean allApproved() { return requirements.stream().allMatch(r -> r.status == Status.APPROVED); }
    public boolean rejected() { return requirements.stream().anyMatch(r -> r.status == Status.REJECTED); }
    public List<Decision> decisions() { return requirements.stream().map(Requirement::snapshot).toList(); }
    public UUID id() { return id; }
    public String tenantId() { return tenantId; }
    public UUID contractId() { return contractId; }
    public int revisionNumber() { return revisionNumber; }
    public Instant effectiveAt() { return effectiveAt; }
    public Instant createdAt() { return createdAt; }
    public long version() { return version; }
}
