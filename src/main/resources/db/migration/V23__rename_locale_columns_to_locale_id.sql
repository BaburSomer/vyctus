-- Rename every column that holds a locale key to locale_id (see CLAUDE.md, Naming: locale_id).
-- PostgreSQL keeps primary keys, foreign keys, unique constraints and indexes on renamed columns.

ALTER TABLE localization.locales      RENAME COLUMN locale          TO locale_id;
ALTER TABLE localization.locales      RENAME COLUMN fallback_locale TO fallback_locale_id;
ALTER TABLE localization.translations RENAME COLUMN locale          TO locale_id;
ALTER TABLE auth.user_preferences     RENAME COLUMN locale          TO locale_id;
