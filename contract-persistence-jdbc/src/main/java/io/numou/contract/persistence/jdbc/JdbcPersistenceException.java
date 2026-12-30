package io.numou.contract.persistence.jdbc;

public final class JdbcPersistenceException extends RuntimeException {
    public JdbcPersistenceException(String message, Throwable cause) { super(message, cause); }
}