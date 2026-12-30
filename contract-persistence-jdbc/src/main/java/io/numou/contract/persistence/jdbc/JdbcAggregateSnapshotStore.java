package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.OptimisticLockingException;

import java.sql.*;
import java.util.*;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/** Shared tenant-scoped storage mechanics for contract child aggregates. */
public final class JdbcAggregateSnapshotStore {
    private final JdbcContractUnitOfWork transactions;
    public JdbcAggregateSnapshotStore(JdbcContractUnitOfWork transactions) {
        this.transactions = Objects.requireNonNull(transactions);
    }

    public <T> Optional<T> findById(String aggregateType, String tenantId, UUID aggregateId,
            AggregateSnapshotCodec<T> codec, Function<T,String> tenantOf, Function<T,UUID> idOf) {
        String sql = "SELECT snapshot_schema_version, snapshot FROM contract_child_aggregate WHERE tenant_id=? AND aggregate_type=? AND aggregate_id=?";
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement(sql)) {
            s.setString(1, tenantId); s.setString(2, aggregateType); s.setObject(3, aggregateId);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) return Optional.empty();
                T aggregate = codec.decode(r.getInt(1), r.getBytes(2));
                verify(aggregate, tenantId, aggregateId, tenantOf, idOf);
                return Optional.of(aggregate);
            }
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to load " + aggregateType, e); }
    }

    public <T> Optional<T> findByContractId(String aggregateType, String tenantId, UUID contractId,
            AggregateSnapshotCodec<T> codec, Function<T,String> tenantOf, Function<T,UUID> idOf,
            Function<T,UUID> contractOf) {
        String sql = "SELECT snapshot_schema_version, snapshot, aggregate_id FROM contract_child_aggregate WHERE tenant_id=? AND aggregate_type=? AND contract_id=?";
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement(sql)) {
            s.setString(1, tenantId); s.setString(2, aggregateType); s.setObject(3, contractId);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) return Optional.empty();
                UUID id = r.getObject(3, UUID.class);
                T aggregate = codec.decode(r.getInt(1), r.getBytes(2));
                verify(aggregate, tenantId, id, tenantOf, idOf);
                if (!contractId.equals(contractOf.apply(aggregate)))
                    throw new IllegalStateException("Decoded aggregate contract identity does not match persistence key");
                if (r.next()) throw new IllegalStateException("Multiple " + aggregateType + " aggregates found for contract");
                return Optional.of(aggregate);
            }
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to load " + aggregateType + " by contract", e); }
    }

    public <T> void save(String aggregateType, T aggregate, AggregateSnapshotCodec<T> codec,
            Function<T,String> tenantOf, Function<T,UUID> idOf, Function<T,UUID> contractOf,
            ToLongFunction<T> versionOf) {
        Objects.requireNonNull(aggregate); Objects.requireNonNull(codec);
        String tenant = require(tenantOf.apply(aggregate), "Tenant");
        UUID id = Objects.requireNonNull(idOf.apply(aggregate), "Aggregate ID");
        UUID contractId = Objects.requireNonNull(contractOf.apply(aggregate), "Contract ID");
        long version = versionOf.applyAsLong(aggregate);
        if (version < 0 || codec.schemaVersion() < 1) throw new IllegalArgumentException("Invalid aggregate or codec version");
        byte[] snapshot = Objects.requireNonNull(codec.encode(aggregate), "Encoded snapshot");
        Connection connection = transactions.connection(tenant);
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT aggregate_version FROM contract_child_aggregate WHERE tenant_id=? AND aggregate_type=? AND aggregate_id=? FOR UPDATE")) {
            select.setString(1, tenant); select.setString(2, aggregateType); select.setObject(3, id);
            try (ResultSet r = select.executeQuery()) {
                if (!r.next()) {
                    try (PreparedStatement insert = connection.prepareStatement("""
                            INSERT INTO contract_child_aggregate
                              (tenant_id, aggregate_type, aggregate_id, contract_id, aggregate_version,
                               snapshot_schema_version, snapshot, created_at, updated_at)
                            VALUES (?, ?, ?, ?, ?, ?, ?, clock_timestamp(), clock_timestamp())
                            """)) {
                        insert.setString(1, tenant); insert.setString(2, aggregateType); insert.setObject(3, id);
                        insert.setObject(4, contractId); insert.setLong(5, version);
                        insert.setInt(6, codec.schemaVersion()); insert.setBytes(7, snapshot); insert.executeUpdate();
                    }
                    return;
                }
                long persistedVersion = r.getLong(1);
                if (version != persistedVersion + 1)
                    throw new OptimisticLockingException(aggregateType, id.toString(), persistedVersion);
                try (PreparedStatement update = connection.prepareStatement("""
                        UPDATE contract_child_aggregate
                           SET contract_id=?, aggregate_version=?, snapshot_schema_version=?, snapshot=?, updated_at=clock_timestamp()
                         WHERE tenant_id=? AND aggregate_type=? AND aggregate_id=? AND aggregate_version=?
                        """)) {
                    update.setObject(1, contractId); update.setLong(2, version); update.setInt(3, codec.schemaVersion());
                    update.setBytes(4, snapshot); update.setString(5, tenant); update.setString(6, aggregateType);
                    update.setObject(7, id); update.setLong(8, persistedVersion);
                    if (update.executeUpdate() != 1) throw new OptimisticLockingException(aggregateType, id.toString(), persistedVersion);
                }
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new OptimisticLockingException(aggregateType, id.toString(), version);
            throw new JdbcPersistenceException("Unable to save " + aggregateType, e);
        }
    }

    private static <T> void verify(T value, String tenant, UUID id,
            Function<T,String> tenantOf, Function<T,UUID> idOf) {
        if (!tenant.equals(tenantOf.apply(value)) || !id.equals(idOf.apply(value)))
            throw new IllegalStateException("Decoded aggregate identity does not match persistence key");
    }
    private static String require(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value;
    }
}