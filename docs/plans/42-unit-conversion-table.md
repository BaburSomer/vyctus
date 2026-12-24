# NUTRITION unit conversion (#42)

Status: decisions D1-D8 accepted by the user as proposed (2026-12-23).
Needed by: #43 (calorie calculation of DIARY meal items). The conversion service itself is part of #34.

## Findings (master de5653a)

- N1 `nutrition.units` holds dimensions, not units: MASS, VOLUME, COUNT, SERVING (V7).
  There is no gram, millilitre, tablespoon or piece, so nothing can be converted.
- N2 `units.name` is varchar(100) and `description` varchar(100), but both hold i18n keys
  (translations MASS, DESCR_MASS ... in V12). CLAUDE.md "i18n keys": varchar(50), UPPER_SNAKE_CASE, CHECK + @Pattern.
- N3 References to `units.name`: `nutrition.food_nutrition_profiles.reference_unit` (FK, varchar(100))
  and `diary.meal_items.unit` (plain column since V25, varchar(100)). No seed rows use them.
- N4 `recipe.recipe_items.unit_oid uuid` and `recipe.recipes.yield_unit_oid uuid` point to a units oid that
  does not exist (units has no oid). Belongs to #35, noted here only.
- N5 Nutrition has no repositories, services or tests yet (#34).

## Proposed design

### Tables (V28__create_unit_conversion_tables.sql)

`nutrition.unit_types` (new, reference data, i18n keys)
| column | type | note |
|---|---|---|
| name | varchar(50) PK | MASS, VOLUME, COUNT, SERVING (moved from units) |
| description | varchar(50) | DESCR_MASS ... |
| enabled | boolean not null default true | |

`nutrition.units` (changed)
| column | type | note |
|---|---|---|
| name | varchar(50) PK | GRAM, MILLILITER, TABLESPOON, PIECE ... |
| description | varchar(50) | DESCR_GRAM ... |
| unit_type | varchar(50) not null | FK -> unit_types |
| to_base_factor | decimal(12,6) null | amount of the base unit of its type in 1 unit; base unit = 1; null for COUNT/SERVING |
| enabled | boolean | unchanged |
CHECK: name/description UPPER_SNAKE_CASE, to_base_factor > 0.

`nutrition.food_unit_conversions` (new, food-specific, also density)
| column | type | note |
|---|---|---|
| food_oid | uuid | PK part |
| preparation_state | varchar(100) | PK part; FK (food_oid, preparation_state) -> food_nutrition_profiles |
| unit | varchar(50) | PK part; FK -> units |
| amount | decimal(10,3) not null | 1 `unit` = `amount` `base_unit`; CHECK > 0 |
| base_unit | varchar(50) not null | FK -> units; CHECK IN ('GRAM', 'MILLILITER'); CHECK unit <> base_unit |
| created, created_by, updated, updated_by, version | | same audit pattern as food_nutrition_profiles |
Examples: EGG/RAW/PIECE = 50 GRAM; LENTIL_SOUP/BOILED/BOWL = 250 MILLILITER;
density: OLIVE_OIL/RAW/MILLILITER = 0.91 GRAM.

### Seed (in V28)
- unit_types: MASS, VOLUME, COUNT, SERVING (the existing translations stay valid).
- units:
  - MASS: MILLIGRAM 0.001, GRAM 1, KILOGRAM 1000
  - VOLUME: MILLILITER 1, LITER 1000, TEASPOON 5, TABLESPOON 15, TEA_GLASS 100, WATER_GLASS 200, CUP 240
  - COUNT: PIECE, SLICE
  - SERVING: PORTION, BOWL, PLATE
- Backfill before deleting the old unit rows: MASS -> GRAM, VOLUME -> MILLILITER, COUNT -> PIECE,
  SERVING -> PORTION in food_nutrition_profiles.reference_unit and diary.meal_items.unit.
- Translations (en, tr, de) for every new unit key and DESCR_ key in localization.translations.
- No food-specific rows (there are no foods in the seed).

### Conversion rule (implemented in #34, documented here)
convert(food, preparationState, amount, fromUnit, toUnit):
1. fromUnit = toUnit: amount.
2. Same unit type and both factors set: amount * from.factor / to.factor.
3. Food-specific row for fromUnit: amount * row.amount in row.base_unit, then continue with 2.
4. MASS <-> VOLUME: density row (unit MILLILITER -> GRAM, or GRAM -> MILLILITER) of the food.
5. Otherwise UnconvertibleUnitException.

## Decisions (accepted 2026-12-23)
- D1 Split dimensions and units: new `unit_types`, `units` gets real units (recommended),
  or keep `units` as it is and add a separate unit table.
- D2 Generic conversion as `to_base_factor` on units (recommended, no n*n rows),
  or a separate `unit_conversions(from_unit, to_unit, factor)` table.
- D3 Food-specific conversions per food AND preparation state (recommended: 1 cup raw rice 185 g,
  cooked 160 g), or per food only.
- D4 Density as a food-specific row MILLILITER -> GRAM (recommended, no extra column),
  or a `density` column on food_nutrition_profiles.
- D5 Seed unit list above (Turkish kitchen units TEA_GLASS 100 ml and WATER_GLASS 200 ml included; no ounce/pound).
- D6 Unit keys follow the i18n key rule: varchar(50) + CHECK + @Pattern (also unit_types).
- D7 Also shrink `food_nutrition_profiles.reference_unit` and `diary.meal_items.unit` to varchar(50)
  (and MealItem @Column length) in V28 for consistency (recommended).
- D8 Audit + version columns on food_unit_conversions like the other nutrition data tables (recommended).

## Steps (one layer per step, RED then GREEN, user commits each)
1. Migration: `config/NutritionMigrationTest` (tables/columns, FKs, CHECKs, seed units and factors,
   no cross-schema FK) -> V28. The RED step also updates the translation counts of
   LocalizationMigrationTest (156 -> 246) and TranslationRepositoryTest (52 -> 82 per locale) and adds
   unit_types to the reference-key check. Backfill verified manually (V1-V27, rows with MASS/COUNT, then V28).
   `version` is a plain int NOT NULL (JPA @Version), like the other nutrition tables since V19.
2. Entities, DTOs, mappers: `UnitType` (new), `Unit` (unitType, toBaseFactor, 50 + @Pattern),
   `FoodUnitConversion` + `FoodUnitConversionId` (new); DTOs and MapStruct mappers with mapper tests;
   `NutritionEntityPersistenceTest` (TestEntityManager) -> GREEN.
3. Repositories: `UnitTypeRepository`, `UnitRepository` (`retrieveUnitsForUnitType(String unitType)`,
   ordered by to_base_factor, nulls last, then name), `FoodUnitConversionRepository`
   (`retrieveConversionsForFood(UUID foodOid)` and `retrieveConversionsForFoodAndPreparationState(UUID, String)`,
   the lookup of the conversion rule) with @Query + tests -> GREEN, closes #42.
The UnitConversionService (rule above) goes to #34.
