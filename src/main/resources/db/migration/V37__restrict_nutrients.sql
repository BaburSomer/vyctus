-- Calories and nutrients are never negative (GitHub issue #73). A nutrient that is not known is null.
-- An existing row that breaks the rule stops the migration.
ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT chk_food_nutrition_profiles_calories CHECK (calories >= 0);
ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT chk_food_nutrition_profiles_proteins CHECK (proteins >= 0);
ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT chk_food_nutrition_profiles_carbs    CHECK (carbs >= 0);
ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT chk_food_nutrition_profiles_fat      CHECK (fat >= 0);
ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT chk_food_nutrition_profiles_fiber    CHECK (fiber >= 0);
