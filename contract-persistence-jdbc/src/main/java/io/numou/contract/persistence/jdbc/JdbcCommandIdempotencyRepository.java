package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.CommandIdempotencyRepository;
import io.numou.contract.application.CommandReceipt;

import java.sql.*;
import java.util.Objects;
import java.util.Optional;

/** Durable idempotency receipts. The unique tenant/command/key constraint arbitrates races. */
public final class JdbcCommandIdempotencyRepository implements CommandIdempotencyRepository {
    private final JdbcContractUnitOfWork transactions;
    public JdbcCommandIdempotencyRepository(JdbcContractUnitOfWork transactions) { this.transactions = Objects.requireNonNull(transactions); }

    @Override public Optional<CommandReceipt> find(String tenant, String command, String key) {
        try (PreparedStatement s = transactions.connection(tenant).prepareStatement("""
                SELECT request_hash, status, result_reference, failure_code, created_at, updated_at
                  FROM contract_command_receipt WHERE tenant_id=? AND command_name=? AND idempotency_key=?
                """)) {
            s.setString(1, tenant); s.setString(2, command); s.setString(3, key);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) return Optional.empty();
                return Optional.of(new CommandReceipt(tenant, command, key, r.getString(1),
                        CommandReceipt.Status.valueOf(r.getString(2)), Optional.ofNullable(r.getString(3)),
                        Optional.ofNullable(r.getString(4)), r.getTimestamp(5).toInstant(), r.getTimestamp(6).toInstant()));
            }
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to read idempotency receipt", e); }
    }

    @Override public boolean insertIfAbsent(CommandReceipt receipt) {
        try (PreparedStatement s = transactions.connection(receipt.tenantId()).prepareStatement("""
                INSERT INTO contract_command_receipt
                  (tenant_id, command_name, idempotency_key, request_hash, status, result_reference,
                   failure_code, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (tenant_id, command_name, idempotency_key) DO NOTHING
                """)) {
            bind(s, receipt); return s.executeUpdate() == 1;
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to insert idempotency receipt", e); }
    }

    @Override public void replace(CommandReceipt receipt) {
        try (PreparedStatement s = transactions.connection(receipt.tenantId()).prepareStatement("""
                UPDATE contract_command_receipt SET status=?, result_reference=?, failure_code=?, updated_at=?
                 WHERE tenant_id=? AND command_name=? AND idempotency_key=? AND request_hash=? AND status='PROCESSING'
                """)) {
            s.setString(1, receipt.status().name()); s.setString(2, receipt.resultReference().orElse(null));
            s.setString(3, receipt.failureCode().orElse(null)); s.setTimestamp(4, Timestamp.from(receipt.updatedAt()));
            s.setString(5, receipt.tenantId()); s.setString(6, receipt.commandName());
            s.setString(7, receipt.idempotencyKey()); s.setString(8, receipt.requestHash());
            if (s.executeUpdate() != 1) throw new IllegalStateException("Receipt missing, changed, or no longer PROCESSING");
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to update idempotency receipt", e); }
    }

    private static void bind(PreparedStatement s, CommandReceipt r) throws SQLException {
        s.setString(1, r.tenantId()); s.setString(2, r.commandName()); s.setString(3, r.idempotencyKey());
        s.setString(4, r.requestHash()); s.setString(5, r.status().name());
        s.setString(6, r.resultReference().orElse(null)); s.setString(7, r.failureCode().orElse(null));
        s.setTimestamp(8, Timestamp.from(r.createdAt())); s.setTimestamp(9, Timestamp.from(r.updatedAt()));
    }
}