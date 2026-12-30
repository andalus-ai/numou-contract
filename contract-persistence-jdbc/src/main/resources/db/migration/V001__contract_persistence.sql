CREATE TABLE contract_aggregate (
    tenant_id text NOT NULL,
    contract_id uuid NOT NULL,
    contract_reference text NOT NULL,
    aggregate_version bigint NOT NULL CHECK (aggregate_version >= 0),
    snapshot bytea NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    PRIMARY KEY (tenant_id, contract_id),
    CONSTRAINT uq_contract_tenant_reference UNIQUE (tenant_id, contract_reference)
);

CREATE TABLE contract_command_receipt (
    tenant_id text NOT NULL,
    command_name text NOT NULL,
    idempotency_key text NOT NULL,
    request_hash text NOT NULL,
    status text NOT NULL CHECK (status IN ('PROCESSING', 'COMPLETED', 'FAILED')),
    result_reference text,
    failure_code text,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    PRIMARY KEY (tenant_id, command_name, idempotency_key),
    CHECK ((status = 'COMPLETED' AND result_reference IS NOT NULL AND failure_code IS NULL)
        OR (status = 'FAILED' AND result_reference IS NULL AND failure_code IS NOT NULL)
        OR (status = 'PROCESSING' AND result_reference IS NULL AND failure_code IS NULL))
);

CREATE TABLE contract_event_outbox (
    event_id uuid PRIMARY KEY,
    tenant_id text NOT NULL,
    event_type text NOT NULL,
    schema_version integer NOT NULL CHECK (schema_version > 0),
    aggregate_type text NOT NULL,
    aggregate_id text NOT NULL,
    occurred_at timestamptz NOT NULL,
    correlation_id text,
    causation_id text,
    payload jsonb NOT NULL,
    delivery_state text NOT NULL CHECK (delivery_state IN ('PENDING', 'IN_FLIGHT', 'PUBLISHED')),
    attempts integer NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    next_attempt_at timestamptz NOT NULL,
    lease_owner text,
    lease_token uuid,
    lease_until timestamptz,
    published_at timestamptz,
    last_error text,
    CHECK ((delivery_state = 'IN_FLIGHT' AND lease_owner IS NOT NULL AND lease_token IS NOT NULL AND lease_until IS NOT NULL)
        OR (delivery_state <> 'IN_FLIGHT' AND lease_owner IS NULL AND lease_token IS NULL AND lease_until IS NULL))
);
CREATE INDEX ix_contract_outbox_pending ON contract_event_outbox (tenant_id, next_attempt_at, occurred_at)
    WHERE delivery_state = 'PENDING';

CREATE TABLE contract_event_inbox (
    tenant_id text NOT NULL,
    consumer_id text NOT NULL,
    event_id uuid NOT NULL,
    received_at timestamptz NOT NULL,
    PRIMARY KEY (tenant_id, consumer_id, event_id)
);

ALTER TABLE contract_aggregate ENABLE ROW LEVEL SECURITY;
ALTER TABLE contract_aggregate FORCE ROW LEVEL SECURITY;
ALTER TABLE contract_command_receipt ENABLE ROW LEVEL SECURITY;
ALTER TABLE contract_command_receipt FORCE ROW LEVEL SECURITY;
ALTER TABLE contract_event_outbox ENABLE ROW LEVEL SECURITY;
ALTER TABLE contract_event_outbox FORCE ROW LEVEL SECURITY;
ALTER TABLE contract_event_inbox ENABLE ROW LEVEL SECURITY;
ALTER TABLE contract_event_inbox FORCE ROW LEVEL SECURITY;

CREATE POLICY contract_aggregate_tenant ON contract_aggregate
    USING (tenant_id = current_setting('app.tenant_id', true))
    WITH CHECK (tenant_id = current_setting('app.tenant_id', true));
CREATE POLICY contract_receipt_tenant ON contract_command_receipt
    USING (tenant_id = current_setting('app.tenant_id', true))
    WITH CHECK (tenant_id = current_setting('app.tenant_id', true));
CREATE POLICY contract_outbox_tenant ON contract_event_outbox
    USING (tenant_id = current_setting('app.tenant_id', true))
    WITH CHECK (tenant_id = current_setting('app.tenant_id', true));
CREATE POLICY contract_inbox_tenant ON contract_event_inbox
    USING (tenant_id = current_setting('app.tenant_id', true))
    WITH CHECK (tenant_id = current_setting('app.tenant_id', true));