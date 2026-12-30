CREATE TABLE contract_child_aggregate (
    tenant_id text NOT NULL,
    aggregate_type text NOT NULL,
    aggregate_id uuid NOT NULL,
    contract_id uuid NOT NULL,
    aggregate_version bigint NOT NULL CHECK (aggregate_version >= 0),
    snapshot_schema_version integer NOT NULL CHECK (snapshot_schema_version > 0),
    snapshot bytea NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    PRIMARY KEY (tenant_id, aggregate_type, aggregate_id)
);
CREATE INDEX ix_contract_child_contract ON contract_child_aggregate (tenant_id, aggregate_type, contract_id);

ALTER TABLE contract_child_aggregate ENABLE ROW LEVEL SECURITY;
ALTER TABLE contract_child_aggregate FORCE ROW LEVEL SECURITY;
CREATE POLICY contract_child_aggregate_tenant ON contract_child_aggregate
    USING (tenant_id = current_setting('app.tenant_id', true))
    WITH CHECK (tenant_id = current_setting('app.tenant_id', true));
