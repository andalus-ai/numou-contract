package io.numou.contract.persistence.jdbc;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToLongFunction;

abstract class AbstractJdbcAggregateRepository<T> {
    private final JdbcAggregateSnapshotStore store;
    private final String aggregateType;
    private final AggregateSnapshotCodec<T> codec;
    private final Function<T,String> tenantOf;
    private final Function<T,UUID> idOf;
    private final Function<T,UUID> contractOf;
    private final ToLongFunction<T> versionOf;

    AbstractJdbcAggregateRepository(JdbcAggregateSnapshotStore store, String aggregateType,
            AggregateSnapshotCodec<T> codec, Function<T,String> tenantOf, Function<T,UUID> idOf,
            Function<T,UUID> contractOf, ToLongFunction<T> versionOf) {
        this.store=store; this.aggregateType=aggregateType; this.codec=codec; this.tenantOf=tenantOf;
        this.idOf=idOf; this.contractOf=contractOf; this.versionOf=versionOf;
    }
    public Optional<T> findById(String tenantId, UUID id) {
        return store.findById(aggregateType, tenantId, id, codec, tenantOf, idOf);
    }
    public void save(T aggregate) {
        store.save(aggregateType, aggregate, codec, tenantOf, idOf, contractOf, versionOf);
    }
    public Optional<T> findByContractId(String tenantId, UUID contractId) {
        return store.findByContractId(aggregateType, tenantId, contractId, codec, tenantOf, idOf, contractOf);
    }
}