package io.numou.contract.application;
import io.numou.contract.domain.ContractObligation;
import java.util.Optional;
import java.util.UUID;
public interface ContractObligationRepository { Optional<ContractObligation> findById(String tenantId,UUID obligationId); void save(ContractObligation obligation); }