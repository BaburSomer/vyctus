# #43 Validate DIARY meal item references and calculate calories

Issue: https://github.com/BaburSomer/vyctus/issues/43
Includes finding 23 of [the codebase review](../reviews/2026-12-25-codebase-review.md) and the nutrition values of a recipe,
moved here from [#35](35-recipe-services.md) (D1 b).
Built on: #42 (unit conversion), #34 (nutrition services), #35 (recipe services).

## Findings (master e4764e7)
| # | Where | Finding |
|---|---|---|
| F1 | `MealServiceImpl` | `foodOid` and `recipeOid` of an item are saved without a check; of `unit` only the key rule is checked |
| F2 | `MealServiceImpl` | an item without food and recipe, or with both, fails only at the CHECK `chk_meal_item_target` (finding 23) |
| F3 | `MealItemDTO.calories` | sent by the client and added up to `totalCalories` |
| F4 | `diary.meal_items` | no preparation state, but the nutrition profiles of a food exist per preparation state |
| F5 | `RecipeService` | no nutrition values of a recipe |
| F6 | `NutritionCalculationService.convert` | needs a food; a recipe yield (e.g. KILOGRAM to GRAM) has none |
| F7 | `MealServiceImpl` | the amount is rounded by the column only: calories of the typed amount would not fit the stored one |

No migration inserts meal items and the application has no controller, so `diary.meal_items` is expected to be empty.

## Proposed design
**Migration V40** `V40__add_preparation_state_to_meal_items.sql`
- `preparation_state varchar(50)` with the key rule as CHECK, a plain column without a foreign key.
- CHECK: set for a food, null for a recipe (its ingredients have their own states).
- If a food item exists, the migration stops instead of guessing a state (as V38).

**nutrition**: `NutritionCalculationService.convert(amount, fromUnit, toUnit)` without a food: the same unit, or two units of
the same type with a base factor; otherwise `UnconvertibleUnitException`.

**recipe**: `RecipeService.calculateNutrition(recipeOid, amount, unit)` returns `NutritionValuesDTO` (D3)
- adds up the ingredients through `NutritionCalculationService`, then takes the share that was eaten;
- PORTION: `amount / servings`; any other unit: `amount`, converted to the yield unit, `/ yieldAmount`;
- without a yield, or without a conversion (CUP to GRAM): `UnconvertibleUnitException`; without a yield its message says that
  only PORTION can be used;
- a disabled recipe can be calculated; an unknown one throws the new `UnknownRecipeException` (recipe api);
- the sum is divided last and rounded once more to 2 decimals (HALF_UP).

**diary**: `MealItem` and `MealItemDTO` get `preparationState`. `MealService.insert` and `update` check every written item
before anything is changed. An error names the position of the item where the exception has room for it:
1. exactly one of `foodOid` and `recipeOid`, otherwise `InvalidValueException` for `mealItems[i]`;
2. unit key and amount as today; the amount is rounded to 2 decimals before it is used (F7);
3. food: `isValidFood`, otherwise `UnknownFoodException`; `isValidPreparationState`, otherwise
   `InvalidPreparationStateException`;
4. recipe: `isValidRecipe`, otherwise `UnknownRecipeException`; a preparation state is rejected
   (`InvalidValueException` for `mealItems[i].preparationState`);
5. `isValidUnit`, otherwise `InvalidUnitException`;
6. the calories are calculated (D1 b, see below); each item and the total must be between 0 and 9999.99, the limit of the columns.

**Calories that cannot be calculated (D1 b)**
- Only `MissingNutritionProfileException` and `UnconvertibleUnitException` lead to `calories` of the DTO, also for a recipe.
  An unknown or disabled food, recipe, state or unit is always rejected.
- Without `calories` in the DTO: `InvalidValueException` for `mealItems[i].calories`, with the reason of nutrition (review
  run 2; first the exception of nutrition itself). When the calories can be calculated,
  `calories` of the DTO is ignored.
- An unchanged item (D2 a) whose `calories` differ from the stored ones is a correction of the client: it is calculated
  again, and when that is not possible, the new calories are used (review run 1).
- **D5 (accepted 2026-12-30: a)** A stored item with a new amount that cannot be calculated, while the client
  sends the stored calories or none:
  a) the stored calories are scaled to the new amount (recommended); for another food, recipe, state or unit the item is rejected;
  b) the item is always rejected; c) the old calories are stored as sent.
- The exceptions are caught by the diary, so they must not mark its transaction for rollback: the calculation methods of
  nutrition and recipe declare `noRollbackFor` for the two exceptions. A test with a real commit proves it.

Items of an update that keep their food or recipe, state and unit are not checked against 3 to 5 again, as for
recipe ingredients: a food may have been disabled since. Ignored items (unknown or repeated oid) are not checked at all.
`patchByOid` still ignores items.

Not in this issue: proteins, carbs, fat and fiber of a meal (only calories have a column), energy in KJ, a REST api.

## Decisions (accepted 2026-12-30: D1 b, D2-D5 a; D5 is described above)
- **D1** An item whose calories cannot be calculated (no nutrition profile for the state, or the unit cannot be converted,
  e.g. PIECE of a food without a piece weight):
  a) the meal is rejected with the exception of nutrition, and `calories` of the DTO is always ignored, like
  `totalCalories` today (recommended): every stored value comes from the same calculation, as for recipe ingredients (#35 D2);
  b) `calories` of the DTO is used in this case only, and the meal is rejected when it is missing.
- **D2** `update` of a meal, items whose food or recipe, state, unit and amount did not change:
  a) they keep their stored calories (recommended): editing the note of an old meal does not change its history when a
  food or recipe was corrected since. An item with a new amount is calculated with the current values;
  b) every item is calculated again with the current values.
- **D3** A nutrient that is unknown for one ingredient of a recipe (calories are always known):
  a) it is null in the result (recommended): unknown instead of a total that is too low;
  b) the known values are added up.
- **D4** Existing tests save meals with random food oids and calories of their own, which the new rules reject:
  a) in the RED steps they get real foods whose profile gives the same calories, and a preparation state; the expected
  results stay (recommended). Only the three cases for missing, negative and too large `calories` in
  `shouldRejectInsertAndUpdateWithInvalidItem` change: the first two values are now ignored, the third is tested with
  a calculated value. With D1 b the cases are adapted to the fallback instead;
  b) the affected tests are deleted and written again.

  Affected: `MealServiceImplTest`, `DiaryServiceRoundTripTest`, `MealConcurrentUpdateTest`, `UserDeletionTest`,
  `AuditFieldsServiceIntegrationTest`; only the new column: `DiaryMigrationTest`, `DiaryEntityPersistenceTest`,
  `MealRepositoryTest`, `MealItemMapperTest`, `MealMapperTest`.

## Test classes
- `config/DiaryMigrationTest`: column, key rule, state only and always with a food, no cross-schema foreign key
- `diary/internal/entity/DiaryEntityPersistenceTest`, `diary/internal/mapper/MealItemMapperTest`: the new field
- `nutrition/api/service/impl/NutritionCalculationServiceImplTest`: `convert` without a food: same unit, same type, other type,
  unit without a factor, unknown unit, missing and negative amount
- `recipe/api/service/impl/RecipeServiceImplTest`: PORTION, yield unit, converted unit, no yield, no conversion, unknown nutrient,
  disabled and unknown recipe
- `diary/api/service/impl/MealServiceImplTest`: neither and both references, unknown food, recipe, state and unit, state for a
  recipe, calories of food and recipe items, ignored calories of the DTO, item and total too large, rounded amount,
  unchanged items, changed amount, ignored items; nothing is changed or logged when an item is rejected
- `recipe/api/service/RecipeServiceRoundTripTest`, `diary/api/service/DiaryServiceRoundTripTest`: real services on PostgreSQL,
  also a meal with a food disabled later and a recipe changed later;
  a test with real commits for the calories of the client

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for DIARY preparation state of meal items - #43`: V40, entity, DTO, mapper
2. `RED/GREEN test condition for NUTRITION unit conversion without a food - #43`
3. `RED/GREEN test condition for RECIPE nutrition values - #43`
4. `RED/GREEN test condition for DIARY references of meal items - #43`: checks 1 to 5
5. `RED/GREEN test condition for DIARY calculated calories - #43`: check 6, D1, insert and update
6. `RED/GREEN test condition for DIARY unchanged meal items - #43`: D2
7. `Add round trip tests for DIARY calories on PostgreSQL - closes #43`, also CLAUDE.md (module boundaries: the diary
   references are validated). No RED: all of them passed on
   the first run.
8. From the automated review, run 1: `RED/GREEN test condition for DIARY calories of edited items - #43` (D5) and
   `RED/GREEN test condition for DIARY message of invalid preparation state - #43`, then one `Fix review finding` commit
   (ignored calculated fields are not logged)
9. From the automated review, run 2: `RED/GREEN test condition for DIARY message of missing calories - #43`
10. From the automated review, run 3: `RED/GREEN test condition for DIARY rounded calories of the client - #43`

Then the full suite, the automated review and one pull request.
