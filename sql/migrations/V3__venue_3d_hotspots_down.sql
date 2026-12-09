-- Rollback for V3__venue_3d_hotspots.sql
DROP INDEX IF EXISTS idx_venue_hotspots_venue_id;
DROP TABLE IF EXISTS venue_hotspots;
ALTER TABLE venues DROP COLUMN IF EXISTS model_url;
