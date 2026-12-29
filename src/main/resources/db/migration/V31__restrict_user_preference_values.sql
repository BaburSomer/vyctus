-- Preference values are the Java enums MeasurementSystem and EnergyUnit (GitHub issue #71).
-- V15 inserted them in lower and mixed case. Any other value stops the migration at the CHECK.
-- COLLATE "C": in a database with a Turkish locale upper('metric') would be METRİC.
UPDATE auth.user_preferences
   SET measurement_system = upper(measurement_system COLLATE "C"),
       energy_unit        = upper(energy_unit COLLATE "C");

ALTER TABLE auth.user_preferences ADD CONSTRAINT chk_user_preferences_measurement_system
    CHECK (measurement_system IN ('METRIC', 'IMPERIAL'));
ALTER TABLE auth.user_preferences ADD CONSTRAINT chk_user_preferences_energy_unit
    CHECK (energy_unit IN ('KCAL', 'KJ'));
