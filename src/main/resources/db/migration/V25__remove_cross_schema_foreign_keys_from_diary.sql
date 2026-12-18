-- Modular monolith: no foreign keys across module schemas (GitHub issue #8).
-- The columns stay as plain references; the diary module validates them
-- through the api services of the owning modules.
ALTER TABLE diary.meals          DROP CONSTRAINT meals_fk1;       -- user_oid   -> auth.users
ALTER TABLE diary.health_metrics DROP CONSTRAINT meals_fk1;       -- user_oid   -> auth.users
ALTER TABLE diary.meal_items     DROP CONSTRAINT meal_items_fk2;  -- recipe_oid -> recipe.recipes
ALTER TABLE diary.meal_items     DROP CONSTRAINT meal_items_fk3;  -- food_oid   -> nutrition.foods
ALTER TABLE diary.meal_items     DROP CONSTRAINT meal_items_fk4;  -- unit       -> nutrition.units
