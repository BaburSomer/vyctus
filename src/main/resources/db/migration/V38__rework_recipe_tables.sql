-- Units are referenced by their name, ingredients get a preparation state and an order, the yield is optional and
-- recipes can be disabled (GitHub issue #35).
-- The uuid of a unit cannot be translated into its name: existing rows stop the migration.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM recipe.recipes) THEN
        RAISE EXCEPTION 'recipe.recipes has rows whose yield_unit_oid cannot be translated into a unit name';
    END IF;
END $$;

-- 1. Recipes
ALTER TABLE recipe.recipes DROP CONSTRAINT chk_recipe_yield_unit;
ALTER TABLE recipe.recipes DROP COLUMN yield_unit_oid;
ALTER TABLE recipe.recipes ADD  COLUMN yield_unit varchar(50);
ALTER TABLE recipe.recipes ALTER COLUMN yield_amount DROP NOT NULL;
ALTER TABLE recipe.recipes ADD  COLUMN enabled boolean NOT NULL DEFAULT true;

ALTER TABLE recipe.recipes ADD CONSTRAINT chk_recipes_servings       CHECK (servings > 0);
ALTER TABLE recipe.recipes ADD CONSTRAINT chk_recipes_yield          CHECK ((yield_amount IS NULL) = (yield_unit IS NULL));
ALTER TABLE recipe.recipes ADD CONSTRAINT chk_recipes_yield_amount   CHECK (yield_amount > 0);
ALTER TABLE recipe.recipes ADD CONSTRAINT chk_recipes_yield_unit_key CHECK (yield_unit ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
-- The number of portions is stored in servings only.
ALTER TABLE recipe.recipes ADD CONSTRAINT chk_recipes_yield_unit     CHECK (yield_unit <> 'PORTION');

-- 2. Ingredients (no rows without a recipe): the same food may appear more than once in a recipe
DROP INDEX recipe.idx_recipe_ingredients_2;
CREATE INDEX idx_recipe_ingredients_2 ON recipe.recipe_ingredients (recipe_oid);

ALTER TABLE recipe.recipe_ingredients DROP COLUMN unit_oid;
ALTER TABLE recipe.recipe_ingredients ADD  COLUMN position          int         NOT NULL;
ALTER TABLE recipe.recipe_ingredients ADD  COLUMN preparation_state varchar(50) NOT NULL;
ALTER TABLE recipe.recipe_ingredients ADD  COLUMN unit              varchar(50) NOT NULL;

ALTER TABLE recipe.recipe_ingredients ADD CONSTRAINT chk_recipe_ingredients_position CHECK (position >= 0);
ALTER TABLE recipe.recipe_ingredients ADD CONSTRAINT chk_recipe_ingredients_amount   CHECK (amount > 0);
ALTER TABLE recipe.recipe_ingredients ADD CONSTRAINT chk_recipe_ingredients_preparation_state_key
    CHECK (preparation_state ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
ALTER TABLE recipe.recipe_ingredients ADD CONSTRAINT chk_recipe_ingredients_unit_key
    CHECK (unit ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
