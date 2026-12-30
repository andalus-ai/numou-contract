package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.ContractUnitOfWork;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/** One JDBC transaction shared by adapters; a transaction is bound to one tenant. */
public final class JdbcContractUnitOfWork implements ContractUnitOfWork {
    private final DataSource dataSource;
    private final ThreadLocal<Tx> current = new ThreadLocal<>();

    public JdbcContractUnitOfWork(DataSource dataSource) { this.dataSource = Objects.requireNonNull(dataSource); }

    @Override public Object required(Work work) {
        Objects.requireNonNull(work);
        Tx joined = current.get();
        if (joined != null) {
            try { return work.execute(); }
            catch (RuntimeException | Error failure) { joined.rollbackOnly = true; throw failure; }
        }
        try (Connection connection = dataSource.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            Tx tx = new Tx(connection);
            current.set(tx);
            try {
                Object result = work.execute();
                if (tx.rollbackOnly) throw new IllegalStateException("Transaction marked rollback-only");
                connection.commit();
                return result;
            } catch (RuntimeException | Error failure) {
                rollback(connection, failure);
                throw failure;
            } finally {
                current.remove();
                try { connection.setAutoCommit(previousAutoCommit); } catch (SQLException ignored) { }
            }
        } catch (SQLException failure) { throw new JdbcPersistenceException("Contract transaction failed", failure); }
    }

    Connection connection(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) throw new IllegalArgumentException("Tenant is required");
        Tx tx = current.get();
        if (tx == null) throw new IllegalStateException("Persistence operation requires ContractUnitOfWork.required");
        if (tx.tenantId != null && !tx.tenantId.equals(tenantId))
            throw new IllegalStateException("A contract transaction cannot cross tenant boundaries");
        if (tx.tenantId == null) {
            try (var statement = tx.connection.prepareStatement("SELECT set_config('app.tenant_id', ?, true)")) {
                statement.setString(1, tenantId); statement.execute(); tx.tenantId = tenantId;
            } catch (SQLException failure) {
                tx.rollbackOnly = true;
                throw new JdbcPersistenceException("Unable to establish tenant transaction scope", failure);
            }
        }
        return tx.connection;
    }

    String currentTenantId() {
        Tx tx = current.get();
        if (tx == null || tx.tenantId == null)
            throw new IllegalStateException("Bind tenant scope before accessing tenant-scoped persistence");
        return tx.tenantId;
    }

    private static void rollback(Connection connection, Throwable original) {
        try { connection.rollback(); } catch (SQLException failure) { original.addSuppressed(failure); }
    }
    private static final class Tx {
        private final Connection connection;
        private String tenantId;
        private boolean rollbackOnly;
        private Tx(Connection connection) { this.connection = connection; }
    }
}