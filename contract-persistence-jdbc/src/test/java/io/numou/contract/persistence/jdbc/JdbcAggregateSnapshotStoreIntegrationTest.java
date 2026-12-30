package io.numou.contract.persistence.jdbc;

import io.numou.contract.application.OptimisticLockingException;
import org.junit.jupiter.api.*;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class JdbcAggregateSnapshotStoreIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    record Sample(String tenantId, UUID id, UUID contractId, long version, String value) {}
    static final AggregateSnapshotCodec<Sample> CODEC = new AggregateSnapshotCodec<>() {
        @Override public int schemaVersion() { return 1; }
        @Override public byte[] encode(Sample value) {
            return (value.tenantId()+"\n"+value.id()+"\n"+value.contractId()+"\n"+value.version()+"\n"+value.value())
                    .getBytes(StandardCharsets.UTF_8);
        }
        @Override public Sample decode(int schemaVersion, byte[] bytes) {
            if (schemaVersion != 1) throw new IllegalArgumentException("Unsupported sample schema");
            String[] p = new String(bytes, StandardCharsets.UTF_8).split("\n", 5);
            return new Sample(p[0], UUID.fromString(p[1]), UUID.fromString(p[2]), Long.parseLong(p[3]), p[4]);
        }
    };
    static JdbcContractUnitOfWork uow;
    static JdbcAggregateSnapshotStore store;

    @BeforeAll static void setup() throws Exception {
        PGSimpleDataSource migration = dataSource(POSTGRES.getUsername(), POSTGRES.getPassword());
        new ContractPostgresMigrationRunner(migration).migrate();
        try (var c=migration.getConnection(); var s=c.createStatement()) {
            s.execute("CREATE ROLE child_runtime LOGIN PASSWORD 'child_runtime'");
            s.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO child_runtime");
        }
        uow = new JdbcContractUnitOfWork(dataSource("child_runtime", "child_runtime"));
        store = new JdbcAggregateSnapshotStore(uow);
    }
    static PGSimpleDataSource dataSource(String user, String password) {
        var ds=new PGSimpleDataSource(); ds.setURL(POSTGRES.getJdbcUrl()); ds.setUser(user); ds.setPassword(password); return ds;
    }
    @Test void storesReloadsAndOptimisticallyUpdatesAggregateSnapshots() {
        UUID id=UUID.randomUUID(), contract=UUID.randomUUID();
        Sample first=new Sample("tenant-x",id,contract,0,"initial");
        uow.required(()->{store.save("SAMPLE",first,CODEC,Sample::tenantId,Sample::id,Sample::contractId,Sample::version);return null;});
        Sample loaded=(Sample)uow.required(()->store.findById("SAMPLE","tenant-x",id,CODEC,Sample::tenantId,Sample::id).orElseThrow());
        assertEquals("initial",loaded.value());
        Sample next=new Sample("tenant-x",id,contract,1,"changed");
        uow.required(()->{store.save("SAMPLE",next,CODEC,Sample::tenantId,Sample::id,Sample::contractId,Sample::version);return null;});
        Sample byContract=(Sample)uow.required(()->store.findByContractId("SAMPLE","tenant-x",contract,CODEC,
                Sample::tenantId,Sample::id,Sample::contractId).orElseThrow());
        assertEquals("changed",byContract.value());
        assertThrows(OptimisticLockingException.class,()->uow.required(()->{
            store.save("SAMPLE",next,CODEC,Sample::tenantId,Sample::id,Sample::contractId,Sample::version);return null;
        }));
    }
    @Test void tenantRlsPreventsCrossTenantSnapshotReads() {
        UUID id=UUID.randomUUID(), contract=UUID.randomUUID();
        Sample other=new Sample("tenant-y",id,contract,0,"secret");
        uow.required(()->{store.save("SAMPLE",other,CODEC,Sample::tenantId,Sample::id,Sample::contractId,Sample::version);return null;});
        Object result=uow.required(()->store.findById("SAMPLE","tenant-z",id,CODEC,Sample::tenantId,Sample::id));
        assertTrue(((java.util.Optional<?>)result).isEmpty());
    }
}