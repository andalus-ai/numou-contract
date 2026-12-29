package io.numou.contract.application;
/** Adapter to the identity/mandate/governance capability; never infer authority from party membership. */
public interface SignatoryAuthorityPolicy {
    void assertMaySign(String tenantId, java.util.UUID contractId, String partyReference, String actorReference);
}
