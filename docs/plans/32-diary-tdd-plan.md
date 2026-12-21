# DIARY TDD plan: fixes (#41), repositories (#16) and services (#32)

Status: decisions made 2026-12-18 (see "Decisions").
Reference implementation: auth (layout, tests), localization (read-only reference data service).

## Findings in the current diary code (master ff0b214)

Entities (`diary/internal/entity`)
- F1 `userOid`, `mealOid`, `recipeOid`, `foodOid` are `String`, the columns are `uuid`.
  Inserting a String into a uuid column fails in PostgreSQL. Must be `UUID`.
- F2 `@NotBlank` on `BigDecimal`, `Date`, `Time`, `Timestamp` (Meal, MealItem, HealthMetric).
  `@NotBlank` is only valid for strings; with spring-boot-starter-validation this throws
  `UnexpectedTypeException` on persist. Must be `@NotNull` (as in auth `User`).
  `@Size(max = 50)` on `userOid` is also wrong for a UUID.
- F3 `HealthMetric.measurementTime` still has `unique = true` (dropped in V26).
- F4 `@ToString` on both sides of Meal <-> MealItem: `toString()` recurses
  (StackOverflowError). Needs `@ToString.Exclude` like auth.
- F5 `MealType.name` and `description` are i18n keys (translations in localization):
  max 50 characters, always UPPER_SNAKE_CASE (user, 2026-12-21). The entity (50) is right;
  the schema is wrong (`meal_types.name varchar(100)`, `description text`,
  `meals.meal_type varchar(100)`). No case rule anywhere yet.
- F6 `Meal.mealType` is `updatable = false`; changing the meal type of a meal is not possible.

DTOs (`diary/api/model`)
- F7 `MealDTO.mealItems` is `Set<MealItem>` and `MealItemDTO.meal` is `Meal`: entities in the
  api layer (CLAUDE.md: services expose DTOs only).
- F8 `MealDTO.userOid`, `MealItemDTO.mealOid/recipeOid/foodOid` are `String`,
  `HealthMetricDTO.userOid` is `UUID`: inconsistent.
- F9 No `@Builder` / constructors (auth DTOs have `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`).

Mappers (`diary/internal/mapper`)
- F10 No mapper tests. MealMapper does not use MealItemMapper for the items;
  MealItemMapper does not map `meal.oid` <-> `mealOid`.

Missing
- F11 No repositories (#16), no services (#32), no `diary/api/exception`.
- F12 Reference validation (CLAUDE.md module boundaries): `user_oid` via auth `UserService`
  (exists), `recipe_oid` via a recipe api service (#35, not there), `food_oid` and `unit`
  via a nutrition api service (#34, not there).

## Issues

- #41 Fix DIARY entities, DTOs and mappers (F1–F10)
- #16 Create repository functionality for DIARY
- #32 Create service functionality for DIARY
- Follow-ups, not in this plan:
  - #43 Validate DIARY meal item references (food, unit, recipe) and calculate item calories
    through NUTRITION and RECIPE api services (blocked by #34, #35, #42)
  - #42 Create unit conversion table for NUTRITION
  - #22 Make DIARY JSON ready

## Decisions

1. Diary now. Services validate user (auth `UserService.findUserByOid`) and meal type
   (`MealTypeService.isValidMealType`); food, unit and recipe validation in #43.
2. F1–F10 are fixed in #41 before the repositories (#16).
3. All oid fields in entities and DTOs are `UUID`.
4. `MealDTO.mealItems` is `List<MealItemDTO>`; `MealItemDTO` has no `meal`, keeps `mealOid` (UUID).
5. Meal is the aggregate root: meal items are saved, changed and deleted only through
   `MealService` (cascade, orphanRemoval). No `MealItemService`; `MealItemRepository`
   only if a query needs it.
6. `Meal.totalCalories` is calculated by `MealService` as the sum of the item calories.
7. `MealItem.calories` is sent by the client for now; calculation comes with #43
   (needs nutrition api, preparation_state on meal_items, unit conversion #42).
8. `HealthMetric.bmi` is calculated by `HealthMetricService` from weight (kg) and the
   user's height (cm) from `UserService`: `weight / (height / 100)^2`, scale 2, HALF_UP.
9. Exceptions in `diary/api/exception`: `UnknownUserException`, `InvalidMealTypeException`
   (same pattern as auth `InvalidLocaleException`).

## Services (naming rule list/find/retrieve)

- `MealTypeService` (read-only, `@Transactional(readOnly = true)`, like LocaleService):
  `listMealTypes()`, `findMealTypeByName(String)`, `isValidMealType(String)`.
- `MealService`: `findMealByOid(UUID)`, `retrieveMealsForUser(UUID userOid)`,
  `retrieveMealsForUserAndDate(UUID userOid, Date mealDate)`, `insert`, `update`,
  `patchByOid`, `deleteByOid`. Insert validates user (UserService) and meal type
  (MealTypeService), calculates totalCalories (decision 6).
- `HealthMetricService`: `findHealthMetricByOid(UUID)`,
  `retrieveHealthMetricsForUser(UUID userOid)`, `insert`, `update`, `deleteByOid`.
  Insert validates user and calculates bmi (decision 8).
- All impls: `@Service`, class-level `@Transactional`, constructor injection.

## Repositories (#16)

- `MealTypeRepository extends JpaRepository<MealType, String>` (inherited methods only).
- `MealRepository`: `retrieveMealsForUser`, `retrieveMealsForUserAndDate` (explicit `@Query`).
- `HealthMetricRepository`: `retrieveHealthMetricsForUser` (explicit `@Query`, ordered by
  measurement_time).
  `retrieveClosestHealthMetricForUser(UUID userOid, Timestamp time)`: the metric whose
  measurement time is closest to the given time (before or after; tie -> earlier one),
  `Optional` (user, 2026-12-21).
- Repository tests with Testcontainers (template: auth repository tests), incl. cascade of
  meal items and the unique rules (meal: user/type/date/time; health metric: user/time).

## Step and commit sequence (each step RED + GREEN, one layer per step)

0. #41 fixes
   0a. Mapper tests (plain JUnit, `Mappers.getMapper`, template UserPreferenceMapperTest):
       `MealTypeMapperTest`, `HealthMetricMapperTest`, `MealItemMapperTest`, `MealMapperTest`
       (meal with two items <-> DTO with two item DTOs, mealOid set, UUID fields).
       RED: compile errors / failures from F1, F7–F10. GREEN: DTO and mapper changes, entity types.
   0b. Entity persistence smoke tests (`@DataJpaTest`, Testcontainers) via `TestEntityManager`:
       persist and reload a meal with items and a health metric; `toString()` does not recurse;
       two users can store a health metric at the same measurement time.
       RED: F2–F6. GREEN: entity annotation fixes.
   0c. i18n keys of MealType: `@Pattern` UPPER_SNAKE_CASE on `name` and `description`
       (entity test) and migration `V27__restrict_meal_type_keys.sql`:
       `meal_types.name`, `meal_types.description`, `meals.meal_type` -> `varchar(50)`,
       CHECK constraints for UPPER_SNAKE_CASE on `meal_types` (DiaryMigrationTest).
       CLAUDE.md rule: i18n keys are UPPER_SNAKE_CASE, max 50 characters.
       Last commit closes #41.
1. #16 repositories: `MealTypeRepository`, `MealRepository` (incl. cascade of items and the
   unique rule user/type/date/time), `HealthMetricRepository` (unique rule user/time).
   One RED + GREEN per repository; last commit closes #16.
2. #32 services: `MealTypeService`, `HealthMetricService`, `MealService`
   (+ exceptions, bean registration test like AuthServiceBeanTest).
   One RED + GREEN per service; last commit closes #32.

Commit message pattern: `RED/GREEN test condition for DIARY <layer> for <what> - #<issue>`.

No migration expected (schema is fine after V25/V26).
