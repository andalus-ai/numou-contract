package io.numou.contract.application;

import io.numou.contract.domain.ContractComplianceCase;
import java.util.Optional;
import java.util.UUID;

public interface ContractComplianceCaseRepository {
    Optional<ContractComplianceCase> findById(String tenantId, UUID caseId);
    void save(ContractComplianceCase complianceCase);
}
