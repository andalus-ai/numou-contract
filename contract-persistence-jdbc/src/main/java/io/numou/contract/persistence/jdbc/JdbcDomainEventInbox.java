package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.DomainEventInbox;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;
import java.util.UUID;

public final class JdbcDomainEventInbox implements DomainEventInbox {
    private final JdbcContractUnitOfWork transactions;
    public JdbcDomainEventInbox(JdbcContractUnitOfWork transactions) { this.transactions = Objects.requireNonNull(transactions); }

    @Override public boolean recordIfAbsent(String tenantId, String consumerId, UUID eventId) {
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement("""
                INSERT INTO contract_event_inbox (tenant_id, consumer_id, event_id, received_at)
                VALUES (?, ?, ?, clock_timestamp())
                ON CONFLICT (tenant_id, consumer_id, event_id) DO NOTHING
                """)) {
            s.setString(1, tenantId); s.setString(2, consumerId); s.setObject(3, eventId);
            return s.executeUpdate() == 1;
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to record inbox delivery", e); }
    }
}