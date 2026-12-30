package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.*;
import io.numou.contract.domain.Contract;

import java.sql.*;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JdbcVersionedContractRepository implements VersionedContractRepository {
    private final JdbcContractUnitOfWork transactions;
    private final ContractSnapshotCodec codec;
    public JdbcVersionedContractRepository(JdbcContractUnitOfWork transactions, ContractSnapshotCodec codec) {
        this.transactions = Objects.requireNonNull(transactions); this.codec = Objects.requireNonNull(codec);
    }
    @Override public Optional<Contract> findById(String tenantId, UUID contractId) {
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement(
                "SELECT snapshot FROM contract_aggregate WHERE tenant_id=? AND contract_id=?")) {
            s.setString(1, tenantId); s.setObject(2, contractId);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) return Optional.empty();
                Contract value = codec.decode(r.getBytes(1));
                if (!tenantId.equals(value.tenantId()) || !contractId.equals(value.id()))
                    throw new IllegalStateException("Decoded contract identity does not match persistence key");
                return Optional.of(value);
            }
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to load contract", e); }
    }
    @Override public boolean existsByReference(String tenantId, String reference) {
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement(
                "SELECT 1 FROM contract_aggregate WHERE tenant_id=? AND contract_reference=?")) {
            s.setString(1, tenantId); s.setString(2, reference);
            try (ResultSet r = s.executeQuery()) { return r.next(); }
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to check contract reference", e); }
    }
    @Override public void insert(Contract contract) {
        Objects.requireNonNull(contract);
        try (PreparedStatement s = transactions.connection(contract.tenantId()).prepareStatement("""
                INSERT INTO contract_aggregate
                  (tenant_id, contract_id, contract_reference, aggregate_version, snapshot, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, clock_timestamp(), clock_timestamp())
                """)) {
            s.setString(1, contract.tenantId()); s.setObject(2, contract.id()); s.setString(3, contract.reference());
            s.setLong(4, contract.version()); s.setBytes(5, codec.encode(contract)); s.executeUpdate();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new OptimisticLockingException("Contract", contract.id().toString(), contract.version());
            throw new JdbcPersistenceException("Unable to insert contract", e);
        }
    }
    @Override public void update(Contract contract, long expectedPersistedVersion) {
        Objects.requireNonNull(contract);
        if (contract.version() <= expectedPersistedVersion) throw new IllegalArgumentException("Updated version must advance");
        try (PreparedStatement s = transactions.connection(contract.tenantId()).prepareStatement("""
                UPDATE contract_aggregate SET contract_reference=?, aggregate_version=?, snapshot=?, updated_at=clock_timestamp()
                 WHERE tenant_id=? AND contract_id=? AND aggregate_version=?
                """)) {
            s.setString(1, contract.reference()); s.setLong(2, contract.version()); s.setBytes(3, codec.encode(contract));
            s.setString(4, contract.tenantId()); s.setObject(5, contract.id()); s.setLong(6, expectedPersistedVersion);
            if (s.executeUpdate() != 1) throw new OptimisticLockingException("Contract", contract.id().toString(), expectedPersistedVersion);
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to update contract", e); }
    }
    @Override public void save(Contract contract) {
        Optional<Long> persisted = persistedVersion(contract.tenantId(), contract.id());
        if (persisted.isEmpty()) { insert(contract); return; }
        if (contract.version() != persisted.get() + 1)
            throw new OptimisticLockingException("Contract", contract.id().toString(), persisted.get());
        update(contract, persisted.get());
    }
    private Optional<Long> persistedVersion(String tenantId, UUID id) {
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement(
                "SELECT aggregate_version FROM contract_aggregate WHERE tenant_id=? AND contract_id=? FOR UPDATE")) {
            s.setString(1, tenantId); s.setObject(2, id);
            try (ResultSet r = s.executeQuery()) { return r.next() ? Optional.of(r.getLong(1)) : Optional.empty(); }
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to read contract version", e); }
    }
}