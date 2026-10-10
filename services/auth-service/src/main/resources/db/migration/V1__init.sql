CREATE TABLE users (
  id            UUID PRIMARY KEY,
  tenant_id     UUID NOT NULL,
  email         TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  role          TEXT NOT NULL DEFAULT 'agent',
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
