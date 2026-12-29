package io.numou.contract.application;
/** Adapter to numou-governance or another authority provider. */
public interface ApprovalAuthorityPolicy {
    void assertMayApprove(String tenantId, java.util.UUID contractId, String approverPartyReference, String actorReference);
}
