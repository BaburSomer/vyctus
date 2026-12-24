# NUTRITION fixes, repositories and services (#34)

Status: decisions D1-D10 accepted 2026-12-24 (D3 extended with alternate_name). Blocked by #54 (D10).
Workflow: CLAUDE.md working agreement (branch claude/34-nutrition-services, one PR).
Needed by: #43 (diary meal item validation and calorie calculation), #35 (recipe ingredients).

## Findings (master d0ab6f0)

Entities (`nutrition/internal/entity`)
- N1 `Food.oid` has `@JdbcTypeCode(SqlTypes.CHAR)` and `length = 36`: binds the uuid as varchar (same bug as diary in #41).
- N2 `@NotNull` on `@CreationTimestamp created` (Food, FoodNutritionProfile): validation fails on persist (#41 gotcha).
- N3 `FoodNutritionProfile.refAmount` has `@NotBlank` on a BigDecimal (UnexpectedTypeException); proteins, carbs,
  fat, fiber are `@NotNull` but the columns are nullable.
- N4 `Food.name` is `updatable = false` (a food cannot be renamed); `foods.description` is `text`, entity says 100.
- N5 `FoodCategory` and `PreparationState` names/descriptions are i18n keys (values already UPPER_SNAKE_CASE since V12)
  but varchar(100), no CHECK, no @Pattern (CLAUDE.md "i18n keys").
- N6 `foods` has no `enabled` flag; diary.meal_items reference foods by plain `food_oid`, so a hard delete breaks diary history.

DTOs and mappers
- N7 DTOs only `@Data` (+ `@AllArgsConstructor`), no builder; separate `FoodCreationDTO`, `FoodNutritionProfileCreationDTO`.
- N8 `FoodMapper` and `FoodNutritionProfileMapper` are hand-written `@Component`s, not MapStruct; no mapper tests.

Cross-cutting
- N9 `created_by` is NOT NULL everywhere, but no DTO carries it and no service sets it (auth, diary): every real
  insert through a service fails validation. Unit tests mock the repository, so nothing shows it.

Missing
- N10 No repositories (except the #42 unit ones), no services, no `nutrition/api/exception`.

## Proposed design

Services (`nutrition/api/service`, @Service, @Transactional, DTOs only)
- `UnitService` (read-only): listUnitTypes, listUnits, retrieveUnitsForUnitType, findUnitByName, isValidUnit.
- `FoodCategoryService` (read-only): listFoodCategories, findFoodCategoryByName, isValidFoodCategory.
- `PreparationStateService` (read-only): listPreparationStates, findPreparationStateByName, isValidPreparationState.
- `FoodService` (Food = aggregate root with its nutrition profiles and unit conversions):
  findFoodByOid, retrieveFoodsForCategory, isValidFood, insert, update, patchByOid, disableByOid;
  validates category, preparation states and units (InvalidFoodCategoryException, InvalidPreparationStateException,
  InvalidUnitException).
- `NutritionCalculationService`: convert(foodOid, prepState, amount, fromUnit, toUnit) and
  calculateNutrition(foodOid, prepState, amount, unit) -> NutritionValuesDTO (calories, proteins, carbs, fat, fiber,
  2 decimals HALF_UP), conversion rule of docs/plans/42-unit-conversion-table.md;
  UnknownFoodException, MissingNutritionProfileException, UnconvertibleUnitException.

Migration V29 (`V29__restrict_nutrition_reference_keys.sql`)
- food_categories and preparation_states name/description varchar(50) + CHECK UPPER_SNAKE_CASE;
  foods.food_category, food_nutrition_profiles.preparation_state, food_unit_conversions.preparation_state varchar(50).
- foods.enabled boolean NOT NULL DEFAULT true (D7); foods.alternate_name varchar(100) NULL (D3).

## Decisions (accepted 2026-12-24)
- D1 Whole #34 in one PR on claude/34-nutrition-services, steps below (recommended).
- D2 Food is the aggregate root: profiles and conversions are managed only through FoodService, like Meal/MealItem
  (recommended), or separate profile and conversion services.
- D3 `foods.name` stays plain text (user data, max 100, unique, renamable), not an i18n key. New optional column
  `foods.alternate_name varchar(100)` (not unique) for a name in another language (user, 2026-12-24).
- D4 One read-only service per reference table (UnitService, FoodCategoryService, PreparationStateService), as in
  diary/localization (recommended), or one NutritionReferenceDataService.
- D5 proteins, carbs, fat, fiber are optional (nullable, no @NotNull); calories and reference amount required, > 0.
- D6 MapStruct for Food and FoodNutritionProfile; drop the Creation DTOs, one DTO per entity (FoodDTO holds its
  profiles, each profile its conversions) (recommended).
- D7 No hard delete of foods: `disableByOid` sets `enabled = false` (new column in V29), because diary references
  foods (recommended), or hard delete.
- D8 Apply the i18n key rule to food_categories and preparation_states in V29 (recommended).
- D9 NutritionCalculationService as specified above, used by diary in #43 (recommended).
- D10 created_by gap (N9): new separate issue before #34, Spring Data JPA auditing (@CreatedBy/@LastModifiedBy +
  AuditorAware returning "system" until there is authentication) for all modules (recommended), or only set
  createdBy in the nutrition services inside #34. -> GitHub issue #54, done before #34.

## Implementation notes
- References to reference data are plain String fields, like Meal.mealType and FoodUnitConversion:
  `Food.foodCategory`, `FoodNutritionProfile.id.prepState` and `FoodNutritionProfile.refUnit` (the database keeps
  the foreign keys). The services validate them through UnitService, FoodCategoryService and PreparationStateService.
- Food -> FoodNutritionProfile is a JPA aggregate (`@OneToMany(mappedBy = "food", cascade = ALL, orphanRemoval = true)`).
  Unit conversions stay a separate table and repository; FoodService reads and writes them together with the food.
- isValid... of the reference data services and isValidFood accept only existing AND enabled entries.
- FoodService.update replaces profiles (merged by preparation state) and conversions; it deletes the old conversions
  and flushes first, because conversions reference the profiles. patchByOid changes only the non-null fields of the
  food itself (category validated); profiles and conversions change through update.
- NutritionCalculationService.convert does not check that the food exists (generic conversions need no food);
  calculateNutrition does (UnknownFoodException). Disabled foods and units can still be calculated (old meals).
- Step 2d had no RED: the @Service annotations came with the GREEN steps 2a-2c, so NutritionServiceBeanTest
  (beans + food aggregate end to end against PostgreSQL) passed on its first run.

## Steps (each RED and GREEN a separate commit)
0a. Entities + V29: NutritionMigrationTest additions, NutritionEntityPersistenceTest additions (Food, profiles,
    conversions as children) -> fix entities, V29.
0b. DTOs + MapStruct mappers: FoodMapperTest, FoodNutritionProfileMapperTest, FoodCategoryMapperTest,
    PreparationStateMapperTest -> MapStruct mappers, remove hand-written mappers and Creation DTOs.
1.  Repositories: FoodCategoryRepository, PreparationStateRepository, FoodRepository
    (retrieveFoodsForCategory, @Query) + tests.
2a. UnitService, FoodCategoryService, PreparationStateService + tests.
2b. FoodService + exceptions + tests.
2c. NutritionCalculationService + tests (mass, volume, food-specific, density, unconvertible, missing profile).
2d. NutritionServiceBeanTest (all services are beans) - closes #34.
