package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.*;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.UUID;

public final class JdbcDomainEventOutbox implements DurableDomainEventOutbox {
    private final JdbcContractUnitOfWork transactions;
    private final EventPayloadCodec payloadCodec;
    public JdbcDomainEventOutbox(JdbcContractUnitOfWork transactions, EventPayloadCodec payloadCodec) {
        this.transactions = Objects.requireNonNull(transactions); this.payloadCodec = Objects.requireNonNull(payloadCodec);
    }
    @Override public void append(DomainEventEnvelope event) {
        try (PreparedStatement s = transactions.connection(event.tenantId()).prepareStatement("""
                INSERT INTO contract_event_outbox
                  (event_id, tenant_id, event_type, schema_version, aggregate_type, aggregate_id,
                   occurred_at, correlation_id, causation_id, payload, delivery_state, attempts, next_attempt_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, 'PENDING', 0, clock_timestamp())
                """)) {
            s.setObject(1, event.eventId()); s.setString(2, event.tenantId()); s.setString(3, event.eventType());
            s.setInt(4, event.schemaVersion()); s.setString(5, event.aggregateType()); s.setString(6, event.aggregateId());
            s.setTimestamp(7, Timestamp.from(event.occurredAt())); s.setString(8, event.correlationId().orElse(null));
            s.setString(9, event.causationId().orElse(null)); s.setString(10, payloadCodec.encode(event.payload())); s.executeUpdate();
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to append contract event", e); }
    }
    @Override public List<OutboxDelivery> claimPending(String tenantId, String workerId, Instant now, Instant leaseUntil, int limit) {
        if (workerId == null || workerId.isBlank() || !leaseUntil.isAfter(now) || limit < 1)
            throw new IllegalArgumentException("Worker, future lease expiry and positive limit are required");
        String sql = """
                WITH candidates AS (
                  SELECT event_id FROM contract_event_outbox
                   WHERE tenant_id=? AND next_attempt_at<=?
                     AND (delivery_state='PENDING' OR (delivery_state='IN_FLIGHT' AND lease_until<=?))
                   ORDER BY occurred_at, event_id LIMIT ? FOR UPDATE SKIP LOCKED
                )
                UPDATE contract_event_outbox e
                   SET delivery_state='IN_FLIGHT', lease_owner=?, lease_token=gen_random_uuid(),
                       lease_until=?, attempts=attempts+1
                  FROM candidates c WHERE e.event_id=c.event_id AND e.tenant_id=?
                RETURNING e.event_id, e.tenant_id, e.event_type, e.schema_version, e.aggregate_type,
                          e.aggregate_id, e.occurred_at, e.correlation_id, e.causation_id,
                          e.payload::text, e.lease_token, e.lease_until, e.attempts
                """;
        List<OutboxDelivery> result = new ArrayList<>();
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement(sql)) {
            s.setString(1, tenantId); s.setTimestamp(2, Timestamp.from(now)); s.setTimestamp(3, Timestamp.from(now));
            s.setInt(4, limit); s.setString(5, workerId); s.setTimestamp(6, Timestamp.from(leaseUntil)); s.setString(7, tenantId);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    UUID id = r.getObject(1, UUID.class);
                    DomainEventEnvelope event = new DomainEventEnvelope(id, r.getString(2), r.getString(3), r.getInt(4),
                            r.getString(5), r.getString(6), r.getTimestamp(7).toInstant(),
                            Optional.ofNullable(r.getString(8)), Optional.ofNullable(r.getString(9)),
                            payloadCodec.decode(r.getString(10)));
                    result.add(new OutboxDelivery(id, r.getString(2), event, workerId,
                            r.getObject(11, UUID.class), r.getTimestamp(12).toInstant(), r.getInt(13)));
                }
            }
            return List.copyOf(result);
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to claim contract events", e); }
    }
    @Override public void markPublished(String tenantId, UUID eventId, String workerId, UUID leaseToken, Instant publishedAt) {
        updateLease(tenantId, eventId, workerId, leaseToken, """
                UPDATE contract_event_outbox SET delivery_state='PUBLISHED', published_at=?,
                       lease_owner=NULL, lease_token=NULL, lease_until=NULL, last_error=NULL
                 WHERE tenant_id=? AND event_id=? AND delivery_state='IN_FLIGHT'
                   AND lease_owner=? AND lease_token=? AND lease_until > clock_timestamp()
                """, publishedAt, null);
    }
    @Override public void releaseForRetry(String tenantId, UUID eventId, String workerId, UUID leaseToken, Instant retryAt, String failureCode) {
        if (failureCode == null || failureCode.isBlank()) throw new IllegalArgumentException("Failure code is required");
        updateLease(tenantId, eventId, workerId, leaseToken, """
                UPDATE contract_event_outbox SET delivery_state='PENDING', next_attempt_at=?, last_error=?,
                       lease_owner=NULL, lease_token=NULL, lease_until=NULL
                 WHERE tenant_id=? AND event_id=? AND delivery_state='IN_FLIGHT'
                   AND lease_owner=? AND lease_token=? AND lease_until > clock_timestamp()
                """, retryAt, failureCode);
    }
    private void updateLease(String tenantId, UUID eventId, String workerId, UUID token, String sql, Instant at, String detail) {
        try (PreparedStatement s = transactions.connection(tenantId).prepareStatement(sql)) {
            if (detail == null) {
                s.setTimestamp(1, Timestamp.from(at)); s.setString(2, tenantId); s.setObject(3, eventId);
                s.setString(4, workerId); s.setObject(5, token);
            } else {
                s.setTimestamp(1, Timestamp.from(at)); s.setString(2, detail); s.setString(3, tenantId);
                s.setObject(4, eventId); s.setString(5, workerId); s.setObject(6, token);
            }
            if (s.executeUpdate() != 1) throw new IllegalStateException("Outbox lease missing, expired or fenced by a newer claim");
        } catch (SQLException e) { throw new JdbcPersistenceException("Unable to update contract outbox lease", e); }
    }
}