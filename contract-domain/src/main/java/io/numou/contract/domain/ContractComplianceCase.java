package io.numou.contract.domain;

import java.time.Instant;
import java.util.*;

/**
 * Tenant-scoped record of a contractual compliance concern, breach or dispute.
 * Evidence and delivery references point to external systems; this aggregate never stores document bytes.
 */
public final class ContractComplianceCase {
    public enum Kind { COMPLIANCE_REVIEW, BREACH, NON_COMPLIANCE, DISPUTE }
    public enum Severity { LOW, MEDIUM, HIGH, CRITICAL }
    public enum Status { OPEN, NOTICE_ISSUED, RESPONSE_RECEIVED, REMEDIATION_IN_PROGRESS, RESOLVED, CLOSED }
    public enum ResolutionOutcome { COMPLIED, REMEDIED, WAIVED_BY_AUTHORITY, SETTLED, WITHDRAWN, NOT_SUBSTANTIATED }

    public record Notice(String noticeType, String recipientReference, Instant issuedAt,
                         Instant responseDueAt, String deliveryReference, String actorReference) {
        public Notice {
            require(noticeType, "Notice type"); require(recipientReference, "Recipient");
            Objects.requireNonNull(issuedAt); Objects.requireNonNull(responseDueAt);
            if (responseDueAt.isBefore(issuedAt)) throw new IllegalArgumentException("Response due date precedes issue date");
            require(deliveryReference, "Delivery reference"); require(actorReference, "Issuer");
        }
    }
    public record Response(String actorReference, String summary, List<String> evidenceReferences, Instant receivedAt) {
        public Response {
            require(actorReference, "Respondent"); require(summary, "Response summary");
            evidenceReferences = List.copyOf(evidenceReferences == null ? List.of() : evidenceReferences);
            Objects.requireNonNull(receivedAt);
        }
    }
    public record AuditEntry(String action, String actorReference, String detail, Instant occurredAt) {
        public AuditEntry { require(action, "Action"); require(actorReference, "Actor"); detail = detail == null ? "" : detail; Objects.requireNonNull(occurredAt); }
    }

    private final UUID id;
    private final String tenantId;
    private final UUID contractId;
    private final int sourceRevisionNumber;
    private final UUID obligationId;
    private final Kind kind;
    private final Severity severity;
    private final String title;
    private final String description;
    private final String reportedBy;
    private final Instant openedAt;
    private final List<String> evidenceReferences = new ArrayList<>();
    private final List<Notice> notices = new ArrayList<>();
    private final List<Response> responses = new ArrayList<>();
    private final List<AuditEntry> history = new ArrayList<>();
    private Status status = Status.OPEN;
    private ResolutionOutcome resolutionOutcome;
    private String resolutionReference;
    private Instant resolvedAt;
    private long version;

    private ContractComplianceCase(UUID id, String tenantId, UUID contractId, int revision, UUID obligationId,
            Kind kind, Severity severity, String title, String description, String reporter,
            List<String> evidence, Instant openedAt) {
        this.id = Objects.requireNonNull(id); require(tenantId, "Tenant"); this.tenantId = tenantId;
        this.contractId = Objects.requireNonNull(contractId);
        if (revision < 1) throw new IllegalArgumentException("Source revision must be positive");
        this.sourceRevisionNumber = revision; this.obligationId = obligationId;
        this.kind = Objects.requireNonNull(kind); this.severity = Objects.requireNonNull(severity);
        require(title, "Title"); this.title = title; this.description = description == null ? "" : description;
        require(reporter, "Reporter"); this.reportedBy = reporter; this.openedAt = Objects.requireNonNull(openedAt);
        addEvidence(evidence); history.add(new AuditEntry("OPENED", reporter, title, openedAt));
    }

    public static ContractComplianceCase open(String tenantId, UUID contractId, int sourceRevisionNumber,
            UUID obligationId, Kind kind, Severity severity, String title, String description,
            String reporter, List<String> evidenceReferences, Instant openedAt) {
        return new ContractComplianceCase(UUID.randomUUID(), tenantId, contractId, sourceRevisionNumber,
                obligationId, kind, severity, title, description, reporter, evidenceReferences, openedAt);
    }

    public void issueNotice(Notice notice) {
        requireActive(); Objects.requireNonNull(notice);
        if (status == Status.RESPONSE_RECEIVED || status == Status.REMEDIATION_IN_PROGRESS)
            throw new IllegalStateException("A notice cannot be issued after response or remediation has started");
        notices.add(notice); status = Status.NOTICE_ISSUED; version++;
        history.add(new AuditEntry("NOTICE_ISSUED", notice.actorReference(), notice.deliveryReference(), notice.issuedAt()));
    }

    public void recordResponse(Response response) {
        requireActive(); Objects.requireNonNull(response);
        if (status != Status.NOTICE_ISSUED) throw new IllegalStateException("A response requires an issued notice");
        responses.add(response); addEvidence(response.evidenceReferences()); status = Status.RESPONSE_RECEIVED; version++;
        history.add(new AuditEntry("RESPONSE_RECEIVED", response.actorReference(), response.summary(), response.receivedAt()));
    }

    public void beginRemediation(String actor, String planReference, Instant at) {
        requireActive(); require(actor, "Actor"); require(planReference, "Remediation plan reference");
        if (status != Status.RESPONSE_RECEIVED && status != Status.NOTICE_ISSUED && status != Status.OPEN)
            throw new IllegalStateException("Remediation cannot start from " + status);
        status = Status.REMEDIATION_IN_PROGRESS; version++;
        history.add(new AuditEntry("REMEDIATION_STARTED", actor, planReference, at));
    }

    public void resolve(ResolutionOutcome outcome, String resolutionRef, String actor, Instant at) {
        requireActive(); resolutionOutcome = Objects.requireNonNull(outcome);
        resolutionReference = require(resolutionRef, "Resolution reference"); require(actor, "Resolver");
        resolvedAt = Objects.requireNonNull(at); status = Status.RESOLVED; version++;
        history.add(new AuditEntry("RESOLVED", actor, outcome.name() + ":" + resolutionRef, at));
    }

    public void close(String actor, String closureReference, Instant at) {
        if (status != Status.RESOLVED) throw new IllegalStateException("Only a resolved case can be closed");
        history.add(new AuditEntry("CLOSED", require(actor, "Actor"), require(closureReference, "Closure reference"), at));
        status = Status.CLOSED; version++;
    }

    private void requireActive() {
        if (status == Status.RESOLVED || status == Status.CLOSED) throw new IllegalStateException("Case is terminal");
    }
    private void addEvidence(List<String> references) {
        if (references == null) return;
        for (String reference : references) {
            require(reference, "Evidence reference");
            if (evidenceReferences.contains(reference)) throw new IllegalArgumentException("Evidence reference already recorded: " + reference);
            evidenceReferences.add(reference);
        }
    }
    private static String require(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value;
    }

    public UUID id() { return id; }
    public String tenantId() { return tenantId; }
    public UUID contractId() { return contractId; }
    public int sourceRevisionNumber() { return sourceRevisionNumber; }
    public Optional<UUID> obligationId() { return Optional.ofNullable(obligationId); }
    public Kind kind() { return kind; }
    public Severity severity() { return severity; }
    public String title() { return title; }
    public String description() { return description; }
    public String reportedBy() { return reportedBy; }
    public Instant openedAt() { return openedAt; }
    public Status status() { return status; }
    public List<String> evidenceReferences() { return List.copyOf(evidenceReferences); }
    public List<Notice> notices() { return List.copyOf(notices); }
    public List<Response> responses() { return List.copyOf(responses); }
    public List<AuditEntry> history() { return List.copyOf(history); }
    public Optional<ResolutionOutcome> resolutionOutcome() { return Optional.ofNullable(resolutionOutcome); }
    public Optional<String> resolutionReference() { return Optional.ofNullable(resolutionReference); }
    public Optional<Instant> resolvedAt() { return Optional.ofNullable(resolvedAt); }
    public long version() { return version; }
}
