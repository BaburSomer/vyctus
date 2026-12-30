-- The nutrition profiles of a food exist per preparation state, so a meal item needs one (GitHub issue #43).
-- A recipe has none: every ingredient has its own. The column refers to nutrition without a foreign key.
-- The state of an existing food item is not known: such rows stop the migration.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM diary.meal_items WHERE food_oid IS NOT NULL) THEN
        RAISE EXCEPTION 'diary.meal_items has food items whose preparation state is not known';
    END IF;
END $$;

ALTER TABLE diary.meal_items ADD COLUMN preparation_state varchar(50);

ALTER TABLE diary.meal_items ADD CONSTRAINT chk_meal_items_preparation_state
    CHECK ((food_oid IS NOT NULL) = (preparation_state IS NOT NULL));
ALTER TABLE diary.meal_items ADD CONSTRAINT chk_meal_items_preparation_state_key
    CHECK (preparation_state ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
