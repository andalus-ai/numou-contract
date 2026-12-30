package io.numou.contract.application;

public final class CommandInProgressException extends RuntimeException {
    public CommandInProgressException(String commandName) {
        super("An idempotent request for " + commandName + " is already processing");
    }
}
