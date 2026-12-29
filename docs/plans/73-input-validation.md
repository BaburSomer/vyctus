# #73 Validate inputs and throw api exceptions instead of technical errors

Issue: https://github.com/BaburSomer/vyctus/issues/73
Follow-up of #63 (findings 8, 15, 16, 21, 22, 24-27, 33-35 and 37 of
[the report](../reviews/2026-12-25-codebase-review.md)).

## Findings (master 1b517d8)
Run on 2026-12-29 with a throwaway test (not committed): real services, PostgreSQL 15.5. "new" is not in the report.

| Finding | Call | Result today |
|---|---|---|
| 8 | health metric, height of the user is 0 / weight null | `ArithmeticException` / `NullPointerException` |
| 8 | weight -70 / 0.004 | saved, BMI -24.80 / 0.00 |
| 8 (new) | weight 12345 | `DataIntegrityViolationException` (numeric overflow) |
| 15 | meal items with 500 and -800 calories | saved, total -300 |
| 15 (new) | item amount 0.004 | accepted, the column rounds it to 0.00 |
| 15 (new) | two items with 6000 calories each | `DataIntegrityViolationException` (total overflow) |
| 16 | nutrition profile with reference amount 0.004 | accepted, the column rounds it to 0.00 |
| 21 | null locale id; null user oid in a meal or health metric | `InvalidDataAccessApiUsageException` |
| 22 | meal item without calories, insert and update | `NullPointerException` |
| 22 | `update` of a meal with `mealItems` = null | already fixed by #69: warning, meal unchanged |
| 22 (new) | null as an element of `mealItems` / item without amount | `NullPointerException` / `TransactionSystemException` |
| 24 | conversion with base unit KILOGRAM | `DataIntegrityViolationException` |
| 24 (new) | conversion GRAM -> GRAM / the same unit twice in a profile | `DataIntegrityViolationException` / `DuplicateKeyException` |
| 25 | the same preparation state twice, insert / update | `DuplicateKeyException` / `IllegalStateException` |
| 25 | `nutritionProfiles` or `unitConversions` null | `NullPointerException` |
| 26 | `update` of a disabled food without `enabled` (read) | enabled again |
| 27 | `convert` with NOPE -> NOPE | returns the amount |
| 27 (new) | `convert` with a null unit or amount / amount -1 | `NullPointerException` or `InvalidDataAccessApiUsageException` / -1000 |
| 33 | `MealItem.unit` | the column is varchar(50) since V28; the entity still says 100, no `@Size`, `@Pattern` or CHECK |
| 34 | `translations.key` | varchar(100), no rule. All 246 seeded rows already follow the i18n key rule, the longest key has 24 characters |
| 35 | `UserPreferenceDTO` | no `@Data`, no `equals` |
| 37 | `MealService.patchByOid` | ignores `mealItems` without saying so |

## Proposed design
- **Exceptions** (D1): `com.vyctus.common.api.exception.InvalidValueException` (extends `IllegalArgumentException`) with the
  name of the field and the violated rule. The message does not contain the value: weight and height are personal data.
  Unknown references keep their own exceptions (`UnknownUserException`, `InvalidLocaleException`, `InvalidUnitException`).
  New: `nutrition.api.exception.DuplicateNutritionProfileException` and `DuplicateUnitConversionException`.
- **`com.vyctus.common.validation.ValueRange`**: the allowed range of a value with an optional unit;
  `require(field, value)` rejects null, too small and too large, `requireIfPresent` accepts null. The minimum of a
  positive value is the smallest one its column can store (0.01, for conversions 0.001), so that nothing is rounded to 0.
- **Diary**: null user oid -> `UnknownUserException`; weight, height, item amount, item calories and the meal total are
  checked (D2) before anything is changed or saved. In `MealService.update` only the items that are written are checked,
  after the rules of #69 (repeated, unknown, no item left), which stay as they are.
- **Nutrition**: `FoodServiceImpl.validate` checks lists (D3), duplicates, amounts and nutrients, and that the base unit
  is GRAM or MILLILITER and not the unit itself (`InvalidUnitException`). `convert` checks both units first, then the
  amount. Disabled units can still be converted, because stored foods may use them.
- **Localization**: `isValidLocale(null)` returns false, so auth throws its `InvalidLocaleException`.
- **Migrations**, one per schema: V34 `translations.key` varchar(50) with the key rule (D5); V35 CHECKs for `meal_items`
  (amount > 0, calories >= 0, unit key rule), `meals.total_calories >= 0` and `health_metrics` (weight > 0, bmi >= 0, because the BMI of a very small weight is rounded to 0.00);
  V36 `food_nutrition_profiles.reference_amount > 0`. They change no data: an existing row that breaks a rule stops the
  migration, as in V31. The seed data has no such row.
- **Entities**: matching `@DecimalMin`, `@Size` and `@Pattern`.
- **`UserPreferenceDTO`** gets `@Data`; an ArchUnit rule requires an own `equals` in every DTO (`@Data` itself is not
  visible in the bytecode).
- **Javadoc**: `MealService.patchByOid` ignores `mealItems`; the interfaces name the new exceptions.

Not in this issue:
- required dates and texts without a value (e.g. `mealDate`, `name`): bean validation stops them before the database;
  this stays.
- item unit against the units of nutrition, food or recipe of an item (finding 23): #43. Until then the service
  checks only the key rule of the item unit (added after review run 2; the plan had left it to bean validation).
- the height in `UserService`: the seeded administrator has height 0 and must stay editable.

## Decisions (accepted 2026-12-29, all as recommended)
- **D1** Exception for a value out of range or missing:
  a) one shared `InvalidValueException` in `common` with the field name (recommended).
  Owner's addition: the message must contain the full explanation: the field, what is wrong and what is allowed, e.g.
  `Invalid weight: the value is too small, it must be between 0.01 and 1000 kg`;
  b) an own exception per case (`InvalidWeightException`, `InvalidAmountException`, ...), about seven classes.
- **D2** Limits:
  a) weight 0.01-1000 kg, height for the BMI 50-300 cm, item amount 0.01-9999.99, calories 0-9999.99 per item and per
  meal (recommended). Without a usable height the health metric is rejected. The height limits also catch metres
  entered instead of centimetres (1.68);
  b) only "greater than 0" and the column limit; a height of 1.68 then ends in an error about the BMI.
- **D3** `nutritionProfiles` or `unitConversions` is null in a food `insert` or `update`:
  a) reject (recommended); in an update "null = empty" would silently delete all profiles. An empty list stays allowed;
  b) treat it as an empty list.
- **D4** `FoodDTO.enabled` becomes `Boolean` without a default:
  a) insert without a value: enabled; `update` without a value: keeps the stored state; `patchByOid` changes it when a
  value is given (recommended); today `patchByOid` ignores it silently;
  b) the same, but `patchByOid` keeps ignoring it, with a Javadoc note.
- **D5** Finding 34, `translations.key`:
  a) apply the i18n key rule: varchar(50), CHECK, `@Size`, `@Pattern` (recommended; all existing keys fit);
  b) keep it and name the exception in CLAUDE.md.
- **D6** Existing tests that contradict the new rules. a) Change them in the RED commits (recommended):
  - `NutritionCalculationServiceImplTest.shouldReturnSameAmountForSameUnit` also expects that no unit is looked up, which
    is exactly finding 27: this expectation goes, the expected amount stays;
  - `isEnabled()` of `FoodDTO` becomes `getEnabled()` in `FoodMapperTest` and `NutritionServiceBeanTest`, same expected
    values;
  - the test data `"g"` and `"piece"` becomes `GRAM` and `PIECE` in `MealRepositoryTest` and
    `DiaryEntityPersistenceTest`.

  b) Keep them; then findings 26, 27 and 33 stay open.

## Test classes
- `common/validation/ValueRangeTest`: null, below, at and above both limits; full message without the value
- `HealthMetricServiceImplTest`: invalid weight and invalid height on insert and update (parameterized), null user oid;
  nothing saved
- `MealServiceImplTest`: invalid amount and calories, null item, total too large on insert and update; null user oid; an
  ignored item is not checked
- `FoodServiceImplTest`: invalid amounts and nutrients, base unit, duplicate state, duplicate conversion, null lists;
  enabled on insert, update and patch
- `NutritionCalculationServiceImplTest`: unknown equal units, null units, null and negative amount
- `LocaleServiceImplTest`: null locale id
- `DiaryMigrationTest`, `NutritionMigrationTest`, `LocalizationMigrationTest`: the CHECKs and the column length
- `DiaryEntityPersistenceTest`, `NutritionEntityPersistenceTest`, `TranslationRepositoryTest`: entity constraints
- `ArchitectureTest`, `ArchitectureRulesTest`: DTOs with `equals`
- `DiaryServiceRoundTripTest`, `NutritionServiceRoundTripTest`: smallest accepted values survive a round trip

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for COMMON value range - #73`
2. `RED/GREEN test condition for LOCALIZATION null locale id - #73` (21)
3. `RED/GREEN test condition for LOCALIZATION translation key rule - #73` (34): V34, entity
4. `RED/GREEN test condition for DIARY constraints of amounts and units - #73` (15, 33): V35, entities
5. `RED/GREEN test condition for DIARY health metric input - #73` (8, 21)
6. `RED/GREEN test condition for DIARY meal input - #73` (15, 21, 22)
7. `RED/GREEN test condition for NUTRITION constraints of amounts - #73` (16): V36, entity
8. `RED/GREEN test condition for NUTRITION food input - #73` (16, 24, 25)
9. `RED/GREEN test condition for NUTRITION enabled state of a food - #73` (26)
10. `RED/GREEN test condition for NUTRITION conversion input - #73` (27)
11. `RED/GREEN test condition for ARCHITECTURE DTO equality - #73` (35)
12. `Document input rules of the services - #73` (37): Javadoc, CLAUDE.md section "Input validation"; carries
    `- closes #73`

13. From the automated review, run 1:
    `RED/GREEN test condition for NUTRITION constraints of nutrients - #73`: V37, CHECK (>= 0) for calories, proteins,
    carbs, fat and fiber;
    `RED/GREEN test condition for NUTRITION explanation of invalid food entries - #73`: the messages for a missing list
    entry and an invalid base unit name the place and what is allowed; then one `Fix review finding` commit (CLAUDE.md:
    the rule about rounding to 0 is meant for values that must be positive).
14. From the automated review, run 2: `RED/GREEN test condition for DIARY unit key of meal items - #73`. The test data
    `"g"` in `MealServiceImplTest` becomes `GRAM`, like in D6.

Then the full suite, the automated review and one pull request.
