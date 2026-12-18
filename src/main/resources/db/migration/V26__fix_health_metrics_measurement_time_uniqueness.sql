-- measurement_time must be unique per user only (GitHub issue #8).
-- V5 declared it UNIQUE on its own; idx_health_metrics_2 (user_oid, measurement_time) stays.
ALTER TABLE diary.health_metrics DROP CONSTRAINT health_metrics_measurement_time_key;
