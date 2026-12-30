# #35 RECIPE fixes, repositories and services

Issue: https://github.com/BaburSomer/vyctus/issues/35
Includes findings 28-32 of [the codebase review](../reviews/2026-12-25-codebase-review.md) and the repositories of #19.
Needed by: #43 (recipe reference and calories of a meal item).

## Findings (master 3249469)
The module has two entities and two DTOs, but no mapper, repository, service, exception or test. No migration inserts a
recipe, and the application cannot save one (28, 29), so the tables are expected to be empty.

| # | Where | Finding |
|---|---|---|
| 28 | `Recipe`, `RecipeIngredient` | `created` is `@NotNull` together with `@CreationTimestamp`: nothing can be saved |
| 29 | `Recipe`, `RecipeIngredient` | `@JdbcTypeCode(SqlTypes.CHAR)` sends the uuid as text |
| 30 | `recipes.yield_unit_oid`, `recipe_ingredients.unit_oid` | uuid columns, but the key of `nutrition.units` is its name |
| 31 | `yieldAmount`, `amount` | the entities declare 3 decimals, the columns have 2 |
| 32 | `RecipeIngredient.recipe` | the lazy relation is part of `toString()` |
| R1 | `recipe_ingredients` | no preparation state, but the nutrition profiles of a food exist per preparation state: calories cannot be calculated |
| R2 | `idx_recipe_ingredients_2` | unique on (recipe, food): the same food cannot be used twice in a recipe (butter for the dough and for the tin) |
| R3 | `V18` | `yield_amount` and `yield_unit_oid` are NOT NULL, while `chk_recipe_yield_unit` of the same file still allows a missing amount |
| R4 | `recipes`, `recipe_ingredients` | no CHECK for amounts and servings; `@DecimalMin("0.0")` accepts 0 |
| R5 | `Recipe.description` | the column is `text`, the entity says 100 |
| R6 | `recipe_ingredients` | nothing stores the order of the ingredients |
| R7 | `recipes` | no `enabled` flag; `diary.meal_items.recipe_oid` is a plain reference, a deleted recipe would leave it dangling |
| R8 | `RecipeDTO` | no ingredients; both DTOs have no builder and no empty constructor |

## Proposed design
Recipe is the aggregate root with its ingredients, like Meal with its items.

**Migration V38** `V38__rework_recipe_tables.sql`
- `recipes`: `yield_unit_oid` is replaced by `yield_unit varchar(50)` (key rule as CHECK); `yield_amount` and `yield_unit`
  both set or both null (D4), replaces `chk_recipe_yield_unit`; `yield_unit <> 'PORTION'`; `yield_amount > 0`;
  `servings > 0`; `enabled boolean NOT NULL DEFAULT true` (D6).
- `recipe_ingredients`: `unit_oid` is replaced by `unit varchar(50) NOT NULL` (key rule);
  `preparation_state varchar(50) NOT NULL` (key rule, D2); `position int NOT NULL` (D3); `amount > 0`; the unique index
  (recipe, food) is replaced by a plain index on `recipe_oid` (D3).
- A uuid cannot be translated into a unit name, and every stored recipe has one. If one of the tables has rows, the
  migration stops instead of guessing. No foreign key to another schema.
- `position` is the index in `RecipeDTO.ingredients`; it is not a field of the DTO.

**Services** (`recipe/api/service`)
- `RecipeService`: `listRecipes` (enabled, by name), `findRecipeByOid`, `isValidRecipe` (exists and enabled), `insert`,
  `update`, `patchByOid` (fields of the recipe itself, no ingredients), `disableByOid`.
- No calculation for a whole recipe: it moves to #43 (D1). `recipe` only checks that every ingredient can be calculated (D2).

**Input checks** (before anything is changed)
- name: required, at most 100 characters; servings 1-999; amount and yield amount 0.01-99999.99 (`ValueRange`).
- food, preparation state and units through the nutrition api services; their exceptions are reused
  (`UnknownFoodException`, `InvalidPreparationStateException`, `InvalidUnitException`).
- Every ingredient must be calculable: `NutritionCalculationService.calculateNutrition` is called and its exceptions
  (`MissingNutritionProfileException`, `UnconvertibleUnitException`) reach the caller (D2).
- An ingredient that keeps its food, state and unit is not checked against nutrition again, so that an old recipe can be
  edited after a food was disabled or changed. The same holds for an unchanged yield unit. The amount is always checked.
- New exceptions: `EmptyRecipeException`, `UnknownRecipeIngredientException`, `RecipeNameAlreadyUsedException`.

**As in the other modules**: `VersionCheck`, version of the root raised by every update, oid and version of an `insert`
ignored, one INFO line per change after the flush, MapStruct mappers, one DTO per entity (`RecipeDTO.ingredients`).

Not in this issue: the nutrition values of a recipe (#43), recipes as ingredients of recipes, JSON (#24), the use in diary (#43),
loss of nutrients by cooking.

## Decisions (accepted 2026-12-30: D1 b, D2-D7 a)
- **D1** Scope:
  a) entities, repositories, services and the nutrition calculation in one pull request, which also completes #19
  (recommended);
  b) without the calculation; it then becomes part of #43.
- **D2** Ingredients whose calories cannot be calculated (the food has no profile for the preparation state, or the unit
  cannot be converted, e.g. PIECE of a food without a piece weight). The preparation state becomes a required column in
  both cases.
  a) reject at `insert` and `update` (recommended): the error appears where it can be corrected;
  b) accept; the error appears only when somebody eats the recipe.
- **D3** Ingredient list:
  a) the same food may appear more than once, and the order of the list is stored (recommended);
  b) a food only once per recipe, as today, without a stored order.
- **D4** Yield (e.g. 1200 GRAM), required since V18:
  a) optional, amount and unit only together (recommended): often nobody weighs the finished dish. `servings` stays
  required, so PORTION always works;
  b) stays required.
- **D5** Who owns a recipe:
  a) recipes are shared by all users, like foods, and the name is unique (recommended until there is authentication);
  b) a recipe belongs to a user (`user_oid`), the name is unique per user, and `UserDeletedEvent` must be handled.
- **D6** Deleting:
  a) `disableByOid` as for foods (recommended): meals keep their recipe;
  b) real deletion; meals may then point to a recipe that does not exist.
- **D7** Rules for the ingredients in `insert` and `update`:
  a) the rules of meal items from #69 (recommended): at least one ingredient, otherwise `insert` throws and `update` logs a
  warning and changes nothing; repeated oids are ignored (INFO); unknown oids are ignored (WARN) unless an own ingredient
  is missing too, then the update is rejected;
  b) stricter than meals: every one of these cases throws.

## Recipe names (owner, 2026-12-30, after review run 2)
The same recipe must not exist in different spellings. `insert`, `update` and `patchByOid` normalize the name before they
check and save it:
- NFC form, no space at the ends, exactly one space between two words (any kind of white space counts);
- the first letter of every word becomes a capital letter; the other letters stay as typed ("BBQ" stays "BBQ");
- a word may start with punctuation: "(acılı)" becomes "(Acılı)"; a word that starts with a digit stays as typed;
- `i` with a combining dot (U+0307), the lower case of `İ` in Java and JavaScript, becomes a plain `i` first;
- the length limit holds for the normalized name.

Two names are the same without regard to case, and `i`, `ı`, `I`, `İ` count as the same letter. A unique index on this
expression (V39, replaces the unique constraint on `name`) enforces it; the query of the service uses the same expression.
Only recipes, not foods.

**D8 (accepted 2026-12-30: a)** A word that starts with a small `i`; the name does not tell its language:
  a) `i` becomes `İ` (recommended, like ipek -> İpek): "irmik helvası" -> "İrmik Helvası", but "ice cream" -> "İce Cream";
  a typed capital letter is kept, so "Ice Cream" stays;
  b) `i` becomes `I`: "ice cream" -> "Ice Cream", but "irmik helvası" -> "Irmik Helvası".

## For #43 (moved from here by D1 b)
`calculateNutrition(recipeOid, amount, unit)` in the recipe api adds up the ingredients through
`NutritionCalculationService` and takes the share that was eaten:
- unit PORTION: `amount / servings`; any other unit: `amount`, converted to the yield unit, `/ yieldAmount`;
- without a yield, or without a conversion (cup to gram), `UnconvertibleUnitException`;
- a nutrient that is unknown for one ingredient is null in the result, not a total that is too low;
- a disabled recipe can still be calculated, because old meals may use it.

## Test classes
- `config/RecipeMigrationTest`: columns, CHECKs, indexes, no cross-schema foreign key
- `recipe/internal/entity/RecipeEntityPersistenceTest`: round trip, constraints, removal of an ingredient, `toString`
- `recipe/internal/mapper/RecipeMapperTest`, `RecipeIngredientMapperTest`
- `recipe/internal/repository/RecipeRepositoryTest`: enabled recipes by name, name lookup, outdated version
- `recipe/api/service/impl/RecipeServiceImplTest`: every method, input rules, ingredient rules, versions, log lines
- `recipe/api/service/RecipeServiceBeanTest`, `RecipeServiceRoundTripTest`, `RecipeConcurrentUpdateTest`: real services on
  PostgreSQL

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for RECIPE tables and entities - #35`: V38, entities (28-32, R1-R7)
2. `RED/GREEN test condition for RECIPE DTOs and mappers - #35` (R8)
3. `RED/GREEN test condition for RECIPE repository - #35` (also #19)
4. `RED/GREEN test condition for RECIPE reading and inserting - #35`
5. `RED/GREEN test condition for RECIPE updating and disabling - #35`
6. `Add round trip tests for RECIPE services on PostgreSQL - closes #35`: no RED, because all of them
   passed on the first run

7. From the automated review, run 1, one RED/GREEN pair each: `RECIPE log lines of rejected updates` (ignored ingredients are
   logged after the flush), `RECIPE amounts as stored` (rounded to 2 decimals before they are returned),
   `RECIPE messages of rejected input` (no recipe name in the message, a wrong unit names its field); then one
   `Fix review finding` commit (Javadoc: the same name at the same moment).

8. `RED/GREEN test condition for RECIPE unique names in any spelling - #35`: V39, repository query
9. `RED/GREEN test condition for RECIPE normalized names - #35`: service
10. From the automated review, run 3: `RED/GREEN test condition for RECIPE names with combining dot and punctuation - #35`

Then the full suite, the automated review and one pull request.
