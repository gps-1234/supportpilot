CREATE TABLE tenants (
                         id   UUID PRIMARY KEY,
                         name TEXT NOT NULL
);

CREATE TABLE tickets (
                         id             UUID PRIMARY KEY,
                         tenant_id      UUID NOT NULL REFERENCES tenants(id),
                         customer_email TEXT NOT NULL,
                         subject        TEXT NOT NULL,
                         body           TEXT NOT NULL,
                         status         TEXT NOT NULL DEFAULT 'new',
                         intent         TEXT,
                         priority       TEXT,
                         sentiment      TEXT,
                         classified_by  TEXT,
                         created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_tickets_tenant_created ON tickets (tenant_id, created_at DESC);