# Code base review, 2026-12-25

Issue: https://github.com/BaburSomer/vyctus/issues/63. Reviewed: `src/main` on master 53473cc.
How: see [the plan](../plans/63-codebase-review.md). No code was changed.

**Checked** says how a finding was confirmed: "run" = reproduced with the real services against PostgreSQL 15.5,
"read" = seen in the code only.

**Severity**: high = a normal operation fails or data is lost; medium = wrong result, or a failure in a less common
case; low = wrong kind of error, or a small gap; nit = style, text or rule break without a functional effect.

**Decision** is the owner's: fix (follow-up issue), accept, or drop.

Paths are relative to `src/main/java/com/vyctus/`; migrations are in `src/main/resources/db/migration/`.
An existing migration is never edited: every database fix below means a new migration.

Counts: 7 high, 13 medium, 11 low, 6 nit (37).

## High

| # | File and line | Bug | Checked | Decision |
|---|---|---|---|---|
| 1 | `auth/internal/mapper/UserPreferenceMapper.java:22` | A user preference can never be inserted. The mapper builds a new `User` that holds only the oid, and Hibernate rejects it (`version` is null). The service tests mock the repository, so they pass. Fix: load the user in the service. | run | |
| 2 | `diary/api/service/impl/MealServiceImpl.java:90` | Read a meal, change it, pass it to `update`: this fails when the meal has items. The items keep the `oid` and `version` of the DTO, are merged as detached rows, and lose `createdBy` (`ConstraintViolationException`). An item oid of another meal takes the same path; today only the `createdBy` check stops the item from moving to the wrong meal. Fix: match items by oid within this meal only. | run | |
| 3 | `nutrition/api/service/impl/FoodServiceImpl.java:198` | The same round trip fails for a food with unit conversions. The old rows are deleted first, then the DTO rows are saved with their old `version` (`ObjectOptimisticLockingFailureException`). Fix: do not take the version from the DTO. | run | |
| 4 | `V15__insert_initial_auth_data.sql:2` | The seed users have their height in metres (1.68, 1.63), but the BMI calculation expects centimetres. Every health metric insert for them fails with a numeric overflow. | run | |
| 5 | `V15__insert_initial_auth_data.sql:2` | Migration V15 needs `datestyle` DMY. With PostgreSQL's MDY setting a day above 12 is rejected, so the application cannot start on a new database; day and month of the other date would be swapped. The tests set DMY themselves. Fix: set the date style on the application's connection. | run (the date literals, not a full startup) | |
| 6 | `auth/api/service/impl/UserServiceImpl.java:71` | Concurrent changes overwrite each other without an error. `update` and `patchByOid` never compare `dto.getVersion()` with the stored version, although the README promises optimistic locking. The same in the role, user preference, meal, health metric and food services. | run (user), read (others) | |
| 7 | `auth/api/service/impl/UserServiceImpl.java:89`, `RoleServiceImpl.java:73` | A user with a role or preference, or a role that is assigned, cannot be deleted: foreign key violation instead of a result or an api exception. | run | |

## Medium

| # | File and line | Bug | Checked | Decision |
|---|---|---|---|---|
| 8 | `diary/api/service/impl/HealthMetricServiceImpl.java:98` | BMI without input checks: height 0 (the seeded administrator) gives `ArithmeticException`, a null weight gives `NullPointerException`, and a negative weight is stored with a negative BMI. | run | |
| 9 | `auth/api/service/impl/UserServiceImpl.java:79` | `update` and `patchByOid` return the version from before the update, because nothing is flushed before mapping. The same in the role, user preference, meal and health metric services. Must be fixed together with #6, otherwise the next update of the client is rejected. | run (user, meal), read (others) | |
| 10 | `auth/api/service/impl/UserServiceImpl.java:66` | `insert` takes `oid` and `version` from the DTO. With values of an existing row Hibernate tries to update that row; today only the `createdBy` check stops it. With an oid alone the insert fails. The same in the role, meal, health metric and food services. | run (user), read (others) | |
| 11 | `auth/api/service/impl/UserServiceImpl.java:89` | Deleting a user leaves their meals and health metrics in `diary`. V25 dropped the foreign keys and nothing replaced them for deletes. | run | |
| 12 | `auth/internal/mapper/UserMapper.java:18` | `UserDTO.roles` is ignored on insert, update and patch without an error, and no api service can assign a role. | run (insert), read (others) | |
| 13 | `V2__create_auth_tables.sql:15` | Two people with the same first and last name cannot both be users (unique index `idx_users_2`). | run | |
| 14 | `auth/internal/mapper/UserMapper.java:26` | The roles in a `UserDTO` carry the version of the `user_roles` row, not of the role. | run | |
| 15 | `diary/internal/entity/MealItem.java:67` | Negative amounts and calories are accepted (lines 67 and 74, no CHECK either). Items of 500 and -800 calories give a meal total of -300. | run (calories), read (amount) | |
| 16 | `nutrition/internal/entity/FoodNutritionProfile.java:57` | A reference amount such as 0.004 passes validation and is stored as 0.00. Every later nutrition calculation for the food divides by zero. | run | |
| 17 | `nutrition/api/service/impl/FoodServiceImpl.java:91` | A change of only the unit conversions does not raise the version of the food. Even after #6 is fixed, such a change could still be overwritten. | run | |
| 18 | `auth/internal/entity/UserPreference.java:77` | `measurementSystem` and `energyUnit` accept any text, and the stored values already disagree: V8 defaults to `METRIC` / `KCAL`, V15 seeds `metric`, `imperial`, `kcal`, `kJ`. | run (measurementSystem) | |
| 19 | `src/main/resources/application.properties:8` | The database password is committed in plain text and is the default in every environment. Fix: read it from an environment variable and change it where it is in use. | read | |
| 20 | `common/audit/AuditFieldsListener.java:33` | `updated_by` keeps the first updater for ever. No effect while every auditor is `system`. Already known: decision A2 of #54 says to revisit it with authentication. | read | |

## Low

| # | File and line | Bug | Checked | Decision |
|---|---|---|---|---|
| 21 | `localization/api/service/impl/LocaleServiceImpl.java:50`, `diary/api/service/impl/MealServiceImpl.java:68`, `HealthMetricServiceImpl.java:92` | A null locale id or user oid gives `InvalidDataAccessApiUsageException` instead of `InvalidLocaleException` / `UnknownUserException`. | run | |
| 22 | `diary/api/service/impl/MealServiceImpl.java:138` | A meal item without calories, or `update` with `mealItems` = null (line 90), gives `NullPointerException`. | run | |
| 23 | `diary/api/service/impl/MealServiceImpl.java:73` | A meal item without food and recipe (or with both) fails only at the database CHECK. Fits into #43. | run (neither), read (both) | |
| 24 | `nutrition/api/service/impl/FoodServiceImpl.java:148` | The base unit of a conversion is not validated; anything but GRAM or MILLILITER fails at the database CHECK instead of with `InvalidUnitException`. | run | |
| 25 | `nutrition/api/service/impl/FoodServiceImpl.java:143` | Two profiles with the same preparation state, or a null profile list, give technical exceptions (`IllegalStateException`, `DuplicateKeyException`, `NullPointerException`). | run | |
| 26 | `nutrition/api/model/FoodDTO.java:24` | `update` of a disabled food without an `enabled` value enables it again, because the DTO defaults to true. | run | |
| 27 | `nutrition/api/service/impl/NutritionCalculationServiceImpl.java:49` | `convert` accepts an unknown unit when both units are equal, although the interface documents `InvalidUnitException`. | run | |
| 28 | `recipe/internal/entity/Recipe.java:87`, `RecipeIngredient.java:85` | A recipe cannot be saved: `created` is `@NotNull` together with `@CreationTimestamp`. | run (Recipe), read (RecipeIngredient) | |
| 29 | `recipe/internal/entity/Recipe.java:54`, `RecipeIngredient.java:57` | `@JdbcTypeCode(SqlTypes.CHAR)` sends the uuid as text; insert and find fail in PostgreSQL. | run (Recipe), read (RecipeIngredient) | |
| 30 | `recipe/internal/entity/RecipeIngredient.java:72`, `Recipe.java:76` | Units are referenced by a uuid, but `nutrition.units` has only a name as its key. No unit can be referenced. Known since #42 (N4). | read | |
| 31 | `recipe/internal/entity/RecipeIngredient.java:77`, `Recipe.java:73` | The entities declare 3 decimals, the columns have 2 (V18): 0.125 would be rounded. | read | |

28 to 31 block every use of the recipe module. They are "low" only because it has no repository or service yet; they
belong into #35.

## Nit

| # | File and line | Finding | Decision |
|---|---|---|---|
| 32 | `recipe/internal/entity/RecipeIngredient.java:64` | The lazy `recipe` is part of `toString()`; other entities exclude such relations. | |
| 33 | `diary/internal/entity/MealItem.java:63` | `unit` breaks the i18n key rule of CLAUDE.md: length 100, no `@Size`, `@Pattern` or CHECK. | |
| 34 | `localization/internal/entity/TranslationId.java:22` | `key` is varchar(100) without `@Pattern` or CHECK. Apply the i18n key rule, or name the exception in CLAUDE.md. | |
| 35 | `auth/api/model/UserPreferenceDTO.java:18` | The only DTO without `@Data`, so it has no `equals`. | |
| 36 | `V12__insert_initial_i18n_data.sql:134`, `:177` | Typos: "Deniz Mahsülleri" (Mahsulleri) and "Nüsse und samen" (Samen). | |
| 37 | `diary/api/service/MealService.java:32` | `patchByOid` ignores `mealItems` without saying so; `FoodService` documents the same limit. | |

## Suggested follow-up issues

| Issue | Findings |
|---|---|
| A. Inserts and round-trip updates through the services | 1, 2, 3, 10 |
| B. Optimistic locking and returned version | 6, 9, 14, 17 |
| C. Seed data and startup: heights, date style, preference values, typos, password | 4, 5, 18, 19, 36 |
| D. Deleting users and roles, assigning roles, unique names (needs decisions first) | 7, 11, 12, 13 |
| E. Input validation and api exceptions | 8, 15, 16, 21, 22, 24, 25, 26, 27, 33, 34, 35, 37 |
| Existing issue #35 (recipe) | 28, 29, 30, 31, 32 |
| Existing issue #43 (meal item validation) | 23 |
| With authentication (no issue yet) | 20 |
