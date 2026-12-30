package io.numou.contract.application;

/** Executes all supplied repository and outbox writes in one local transaction. */
@FunctionalInterface
public interface ContractUnitOfWork {
    Object required(Work work);

    @FunctionalInterface
    interface Work { Object execute(); }
}
