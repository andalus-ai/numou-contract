package io.numou.contract.persistence.jdbc;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

import javax.sql.DataSource;
import java.util.Objects;

/** Explicit migration entry point; never runs implicitly from repository construction. */
public final class ContractPostgresMigrationRunner {
    private final DataSource dataSource;
    public ContractPostgresMigrationRunner(DataSource dataSource) { this.dataSource = Objects.requireNonNull(dataSource); }
    public MigrateResult migrate() {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
    }
}