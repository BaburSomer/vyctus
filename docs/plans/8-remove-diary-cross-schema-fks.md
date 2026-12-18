# #8 Remove cross-schema foreign keys from the diary schema (and fix health_metrics uniqueness)

Modular monolith rule (CLAUDE.md, "Module boundaries in the database"): foreign keys only
inside the same schema. `auth.user_preferences -> localization.locales` was already dropped in V21.
The remaining cross-schema foreign keys were all created in V5, all in schema `diary`:

| Constraint | Table.column | References |
|------------|--------------|------------|
| `meals_fk1` | `diary.meals.user_oid` | `auth.users(oid)` |
| `meals_fk1` | `diary.health_metrics.user_oid` | `auth.users(oid)` (same name, other table) |
| `meal_items_fk2` | `diary.meal_items.recipe_oid` | `recipe.recipes(oid)` |
| `meal_items_fk3` | `diary.meal_items.food_oid` | `nutrition.foods(oid)` |
| `meal_items_fk4` | `diary.meal_items.unit` | `nutrition.units(name)` |

Foreign keys inside diary stay: `meals_fk2` (meals.meal_type -> diary.meal_types),
`meal_items_fk1` (meal_items.meal_oid -> diary.meals). The check constraint
`chk_meal_item_target` stays.

## Decisions

1. One migration `V25__remove_cross_schema_foreign_keys_from_diary.sql` drops all five
   constraints with `ALTER TABLE ... DROP CONSTRAINT`. V5 is not edited.
2. The columns stay as plain columns (no data change, no new index; `user_oid` is already
   covered by `idx_meals_2` and `idx_health_metrics_2`).
3. New migration test `config/DiaryMigrationTest` (template: LocalizationMigrationTest):
   - `shouldNotHaveCrossSchemaForeignKeysInAnyModule` over ALL five module schemas
     (auth, diary, localization, nutrition, recipe), so a future cross-schema FK in any
     module fails the build.
   - `shouldKeepForeignKeysInsideDiary` (meals -> meal_types, meal_items -> meals).
   The existing `LocalizationMigrationTest.shouldNotHaveCrossSchemaForeignKeysInLocalizationAndAuth`
   stays unchanged.
4. Service-layer validation of the references (user via UserService, recipe via a recipe
   api service, food and unit via a nutrition api service) is not part of #8: the diary
   module has no repositories or services yet. It is done when the diary services are
   written (new issue).
5. CLAUDE.md: the "Existing cross-schema foreign keys ... (GitHub issue #8)" list is replaced
   by a line that they were removed in V25.
6. Also in #8 (user decision 2026-12-18): `diary.health_metrics.measurement_time` must not be
   unique on its own; only `(user_oid, measurement_time)` is unique. V5 declared
   `measurement_time ... UNIQUE` (constraint `health_metrics_measurement_time_key`).
   `V26__fix_health_metrics_measurement_time_uniqueness.sql` drops it;
   `idx_health_metrics_2 (user_oid, measurement_time)` stays.

## Step 1: cross-schema foreign keys

Test (RED): `src/test/java/com/vyctus/config/DiaryMigrationTest.java`
(`@SpringBootTest` + `@Import(PostgresTestConfiguration.class)`, JdbcTemplate on information_schema):
- `shouldNotHaveCrossSchemaForeignKeysInAnyModule` (fails in RED, lists the five diary FKs)
- `shouldKeepForeignKeysInsideDiary` (already passes; guard for GREEN)

Production (GREEN):
- `src/main/resources/db/migration/V25__remove_cross_schema_foreign_keys_from_diary.sql`
- CLAUDE.md update (decision 5)

## Step 2: health_metrics uniqueness

Tests (RED), added to `DiaryMigrationTest`:
- `shouldNotHaveUniqueConstraintOnMeasurementTimeAlone` (fails in RED)
- `shouldKeepUniqueIndexOnUserOidAndMeasurementTime` (already passes; guard for GREEN)

Production (GREEN):
- `src/main/resources/db/migration/V26__fix_health_metrics_measurement_time_uniqueness.sql`

## Commit sequence

1. `RED test condition for DIARY migration for cross-schema foreign keys - #8`
2. `GREEN test condition for DIARY migration for cross-schema foreign keys - #8`
3. `RED test condition for DIARY migration for health_metrics uniqueness - #8`
4. `GREEN test condition for DIARY migration for health_metrics uniqueness - closes #8`
