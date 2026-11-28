-- EventSphere authentication security events (additive migration; no business tables are altered).
-- Apply to the local database created from database.sql:
--   psql -d eventsphere -f sql/migrations/V1__auth_security_events.sql
-- Rollback: psql -d eventsphere -f sql/migrations/V1__auth_security_events_down.sql

CREATE TABLE IF NOT EXISTS auth_security_events (
    id BIGSERIAL PRIMARY KEY,
    event_type VARCHAR(50) NOT NULL,
    identifier_hash CHAR(64),
    ip_hash CHAR(64),
    risk_score SMALLINT NOT NULL DEFAULT 0,
    risk_level VARCHAR(16) NOT NULL,
    action_taken VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ase_created_at ON auth_security_events (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ase_identifier ON auth_security_events (identifier_hash, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ase_ip ON auth_security_events (ip_hash, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ase_type ON auth_security_events (event_type, created_at DESC);

-- Retention: run periodically (the application also purges once at startup).
-- DELETE FROM auth_security_events WHERE created_at < NOW() - INTERVAL '90 days';
