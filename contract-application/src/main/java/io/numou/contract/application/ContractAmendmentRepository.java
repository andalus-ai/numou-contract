package io.numou.contract.application;
import io.numou.contract.domain.ContractAmendment;import java.util.Optional;import java.util.UUID;
public interface ContractAmendmentRepository { Optional<ContractAmendment> findById(String tenantId,UUID amendmentId); void save(ContractAmendment amendment); }
