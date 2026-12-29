-- Every nutrition calculation divides by the reference amount (GitHub issue #73).
-- An existing row that breaks the rule stops the migration.
ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT chk_food_nutrition_profiles_reference_amount
    CHECK (reference_amount > 0);
