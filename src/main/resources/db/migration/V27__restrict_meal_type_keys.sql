-- Meal type name and description are i18n keys (localization.translations):
-- at most 50 characters, UPPER_SNAKE_CASE (GitHub issue #41).
ALTER TABLE diary.meal_types ALTER COLUMN name        TYPE varchar(50);
ALTER TABLE diary.meal_types ALTER COLUMN description TYPE varchar(50);
ALTER TABLE diary.meals      ALTER COLUMN meal_type   TYPE varchar(50);

ALTER TABLE diary.meal_types ADD CONSTRAINT chk_meal_types_name_key
    CHECK (name ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
ALTER TABLE diary.meal_types ADD CONSTRAINT chk_meal_types_description_key
    CHECK (description ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
