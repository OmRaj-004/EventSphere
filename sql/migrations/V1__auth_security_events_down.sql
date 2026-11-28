-- Reversible migration: removes only the security event table.
--   psql -d eventsphere -f sql/migrations/V1__auth_security_events_down.sql
DROP TABLE IF EXISTS auth_security_events;
