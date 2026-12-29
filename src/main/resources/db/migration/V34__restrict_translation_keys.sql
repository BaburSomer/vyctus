-- Translation keys follow the i18n key rule: at most 50 characters, UPPER_SNAKE_CASE (GitHub issue #73).
-- An existing key that breaks the rule stops the migration.
ALTER TABLE localization.translations ALTER COLUMN key TYPE varchar(50);

ALTER TABLE localization.translations ADD CONSTRAINT chk_translations_key
    CHECK (key ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
