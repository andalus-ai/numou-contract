package io.numou.contract.application;

import java.time.Instant;
import java.util.*;

/** Stable integration contract independent of transport and persistence technology. */
public record DomainEventEnvelope(
        UUID eventId, String tenantId, String eventType, int schemaVersion,
        String aggregateType, String aggregateId, Instant occurredAt,
        Optional<String> correlationId, Optional<String> causationId, Map<String, Object> payload) {
    public DomainEventEnvelope {
        Objects.requireNonNull(eventId, "Event ID");
        require(tenantId, "Tenant"); require(eventType, "Event type");
        if (schemaVersion < 1) throw new IllegalArgumentException("Schema version must be positive");
        require(aggregateType, "Aggregate type"); require(aggregateId, "Aggregate ID");
        Objects.requireNonNull(occurredAt, "Occurred at");
        correlationId = normalize(correlationId); causationId = normalize(causationId);
        Map<String, Object> safe = new LinkedHashMap<>();
        if (payload != null) payload.forEach((key, value) -> safe.put(require(key, "Payload key"), freeze(value)));
        payload = Collections.unmodifiableMap(safe);
    }
    private static Object freeze(Object value) {
        if (value == null || value instanceof String || value instanceof Number || value instanceof Boolean) return value;
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> copy = new LinkedHashMap<>();
            map.forEach((key, nested) -> {
                if (!(key instanceof String stringKey)) throw new IllegalArgumentException("Payload object keys must be strings");
                copy.put(stringKey, freeze(nested));
            });
            return Collections.unmodifiableMap(copy);
        }
        if (value instanceof Collection<?> collection) return collection.stream().map(DomainEventEnvelope::freeze).toList();
        throw new IllegalArgumentException("Payload values must be JSON-compatible primitives, objects or arrays");
    }
    private static Optional<String> normalize(Optional<String> value) {
        if (value == null || value.isEmpty() || value.get().isBlank()) return Optional.empty();
        return value;
    }
    private static String require(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value;
    }
}
