package io.numou.contract.application;
import io.numou.contract.domain.Contract;
import java.util.Optional;
import java.util.UUID;
public interface ContractRepository { Optional<Contract> findById(String tenantId,UUID contractId); boolean existsByReference(String tenantId,String reference); void save(Contract contract); }
