-- EventSphere 3D Venue Explorer & Hotspots migration.
-- Apply to local database:
--   psql -d eventsphere -f sql/migrations/V3__venue_3d_hotspots.sql
-- Rollback:
--   psql -d eventsphere -f sql/migrations/V3__venue_3d_hotspots_down.sql

ALTER TABLE venues
ADD COLUMN IF NOT EXISTS model_url VARCHAR(255);

CREATE TABLE IF NOT EXISTS venue_hotspots (
    id SERIAL PRIMARY KEY,
    venue_id INT NOT NULL REFERENCES venues(id) ON DELETE CASCADE,
    mesh_name VARCHAR(100) NOT NULL,
    zone_title VARCHAR(150) NOT NULL,
    zone_type VARCHAR(50),          -- e.g., 'STAGE', 'SEATING', 'DINING', 'AV_BOOTH'
    capacity INT,
    extra_hourly_rate NUMERIC(10, 2) DEFAULT 0.00,
    description TEXT,
    UNIQUE (venue_id, mesh_name)
);

CREATE INDEX IF NOT EXISTS idx_venue_hotspots_venue_id ON venue_hotspots(venue_id);
