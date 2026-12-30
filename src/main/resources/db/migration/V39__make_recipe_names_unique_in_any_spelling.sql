-- The same recipe must not exist in different spellings (GitHub issue #35): names are unique without regard to case,
-- and i, ı, I and İ count as the same letter. Every query on the name uses the same expression.
ALTER TABLE recipe.recipes DROP CONSTRAINT recipes_name_key;
CREATE UNIQUE INDEX idx_recipes_name ON recipe.recipes (lower(translate(name, 'İIı', 'iii') COLLATE "und-x-icu"));
