package io.numou.contract.application;

/** Executes all supplied repository and outbox writes in one local transaction. */
@FunctionalInterface
public interface ContractUnitOfWork {
    <T> T required(Work<T> work);

    @FunctionalInterface
    interface Work<T> { T execute(); }
}
