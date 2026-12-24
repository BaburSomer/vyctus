-- NUTRITION food categories and preparation states are i18n keys: varchar(50), UPPER_SNAKE_CASE
-- (CLAUDE.md "i18n keys", GitHub issue #34). Foods get an enabled flag (no hard delete, diary references
-- foods by food_oid) and an optional alternate name in another language.

-- 1. Drop the foreign keys on the columns that change type
ALTER TABLE nutrition.foods                   DROP CONSTRAINT foods_fk1;
ALTER TABLE nutrition.food_unit_conversions   DROP CONSTRAINT food_unit_conversions_fk1;
ALTER TABLE nutrition.food_nutrition_profiles DROP CONSTRAINT food_nutrition_profiles_fk3;

-- 2. Key columns to varchar(50)
ALTER TABLE nutrition.food_categories         ALTER COLUMN name              TYPE varchar(50);
ALTER TABLE nutrition.food_categories         ALTER COLUMN description       TYPE varchar(50);
ALTER TABLE nutrition.preparation_states      ALTER COLUMN name              TYPE varchar(50);
ALTER TABLE nutrition.preparation_states      ALTER COLUMN description       TYPE varchar(50);
ALTER TABLE nutrition.foods                   ALTER COLUMN food_category     TYPE varchar(50);
ALTER TABLE nutrition.food_nutrition_profiles ALTER COLUMN preparation_state TYPE varchar(50);
ALTER TABLE nutrition.food_unit_conversions   ALTER COLUMN preparation_state TYPE varchar(50);

-- 3. UPPER_SNAKE_CASE checks
ALTER TABLE nutrition.food_categories ADD CONSTRAINT chk_food_categories_name_key
    CHECK (name ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
ALTER TABLE nutrition.food_categories ADD CONSTRAINT chk_food_categories_description_key
    CHECK (description ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
ALTER TABLE nutrition.preparation_states ADD CONSTRAINT chk_preparation_states_name_key
    CHECK (name ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
ALTER TABLE nutrition.preparation_states ADD CONSTRAINT chk_preparation_states_description_key
    CHECK (description ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');

-- 4. Recreate the foreign keys
ALTER TABLE nutrition.foods ADD CONSTRAINT foods_fk1
    FOREIGN KEY (food_category) REFERENCES nutrition.food_categories(name);
ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT food_nutrition_profiles_fk3
    FOREIGN KEY (preparation_state) REFERENCES nutrition.preparation_states(name);
ALTER TABLE nutrition.food_unit_conversions ADD CONSTRAINT food_unit_conversions_fk1
    FOREIGN KEY (food_oid, preparation_state) REFERENCES nutrition.food_nutrition_profiles(food_oid, preparation_state);

-- 5. Foods: enabled flag and alternate name
ALTER TABLE nutrition.foods ADD COLUMN enabled        boolean      NOT NULL DEFAULT true;
ALTER TABLE nutrition.foods ADD COLUMN alternate_name varchar(100);
