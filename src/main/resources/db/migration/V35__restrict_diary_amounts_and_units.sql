-- Amounts, calories, weight and BMI are in a valid range and the unit of a meal item is an i18n key (GitHub issue #73).
-- An existing row that breaks a rule stops the migration.
ALTER TABLE diary.meals ADD CONSTRAINT chk_meals_total_calories CHECK (total_calories >= 0);

ALTER TABLE diary.meal_items ADD CONSTRAINT chk_meal_items_amount   CHECK (amount > 0);
ALTER TABLE diary.meal_items ADD CONSTRAINT chk_meal_items_calories CHECK (calories >= 0);
ALTER TABLE diary.meal_items ADD CONSTRAINT chk_meal_items_unit_key CHECK (unit ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');

-- The BMI of a very small weight is rounded to 0.00.
ALTER TABLE diary.health_metrics ADD CONSTRAINT chk_health_metrics_weight CHECK (weight > 0);
ALTER TABLE diary.health_metrics ADD CONSTRAINT chk_health_metrics_bmi    CHECK (bmi >= 0);
