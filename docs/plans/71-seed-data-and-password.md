# #71 Fix seed data, date style, preference values and the committed database password

Issue: https://github.com/BaburSomer/vyctus/issues/71
Follow-up of #63 (findings 4, 5, 18, 19 and 36 of [the report](../reviews/2026-12-25-codebase-review.md)).

## Findings (master ec675f9)
Tried on 2026-12-29 with throwaway copies (not committed) on PostgreSQL 15.5 with its default date style `ISO, MDY`.

| Finding | Today |
|---|---|
| 4 | `auth.users.height` is in cm for the BMI, V15 seeds 1.68 and 1.63 (m). The administrator has 0.0. |
| 5 | A new database stops at V15: `date/time field value out of range`. V15 is the only migration with such literals. The tests hide it: `PostgresTestConfiguration` and `init-test-db.sql` set DMY. |
| 18 | `UserPreference.measurementSystem` and `energyUnit` are free text. V8 defaults to `METRIC` / `KCAL`, V15 seeds `metric`, `imperial`, `kcal`, `kJ`, a test stores `royal` / `Joule`. |
| 19 | `application.properties` holds the password in plain text, and an older one in a comment. The repository is public, and the password is also in its history. |
| 36 | `FISH_SEAFOOD` / `tr` is "Balık ve Deniz Mahsülleri", `NUTS_SEEDS` / `de` is "Nüsse und samen". |

What the trial showed:
- `spring.flyway.init-sqls=SET datestyle TO DMY`: all migrations run and the application starts, dates are correct. The value must not contain a comma, because the property is a list.
- `spring.datasource.hikari.connection-init-sql`: works in the application, but not in the tests. There Flyway opens
  its own connection to the container, outside the pool.
- Without a password property the application takes `SPRING_DATASOURCE_PASSWORD` from the environment. If it is
  missing, the start fails with "no password was provided". With `${VYCTUS_DB_PASSWORD}` in the file a missing variable
  is sent as literal text, and the message is a misleading "password authentication failed".
- The tests need no password property; Testcontainers supplies its own.

## Proposed design
- **Date style** (D1): the Flyway callback `db/migration/beforeEachMigrate.sql` with `SET LOCAL datestyle TO DMY`, valid
  only inside the transaction of a migration. Step 1 used `spring.flyway.init-sqls`; the automated review found that
  Flyway borrows its connections from the pool and the setting stayed on them (step 6). Only the migrations contain date literals; the
  application binds dates as parameters. The test container keeps the PostgreSQL default, so that every test run proves
  the start on a normal database; `init-test-db.sql` goes.
- **V30__fix_seed_user_heights.sql**: heights above 0 and below 3 are metres: multiply by 100.
  Rows already corrected by hand stay unchanged. The administrator keeps 0 (height 0 in the BMI is finding 8, #73).
- **Preference values** (D2, D3): enums `MeasurementSystem` and `EnergyUnit` in `auth/api/model`, used by the entity
  (`@Enumerated(EnumType.STRING)`) and the DTO.
  **V31__restrict_user_preference_values.sql**: stored values to upper case, then a CHECK per column. A value that is
  still unknown stops the migration with the constraint name; it is not replaced silently.
  `upper(... COLLATE "C")`, because in a database with a Turkish locale `upper('metric')` is `METRİC` (tried with the ICU
  locale tr-TR).
- **V32__fix_seed_translation_typos.sql**: "Balık ve Deniz Mahsulleri", "Nüsse und Samen".
- **Password** (D4): both password lines and the commented user name leave `application.properties`; the README gets a
  short section on starting the application with `SPRING_DATASOURCE_PASSWORD`.
- The history is not rewritten: copies of a public repository cannot be called back. Changing the password in the
  database is what helps. The owner does this (`ALTER ROLE vyctus_admin PASSWORD '...'`).

## Decisions (accepted 2026-12-29, all as recommended)
- **D1** Where the date style is set:
  a) for Flyway only, tests on the PostgreSQL default (recommended); `PostgresConnectionTest` then expects MDY instead
  of DMY;
  b) for Flyway and for every connection of the pool; `PostgresConnectionTest` stays as it is, two settings to maintain.
- **D2** Allowed values:
  a) `METRIC`, `IMPERIAL` and `KCAL`, `KJ` (recommended); upper case like the defaults of V8 and all other keys;
  b) other or additional values.
- **D3** How the values are restricted:
  a) Java enums plus CHECK (recommended); a wrong value does not compile, and later conversions can rely on it;
  b) `String` with `@Pattern` plus CHECK, as for the i18n keys; a wrong value fails only when it is saved.
  Both change existing tests that use other values: with a) the inputs and expected values in
  `UserPreferenceRepositoryTest`, `UserPreferenceMapperTest`, `UserPreferenceServiceImplTest` and
  `AuthServiceRoundTripTest`, with b) at least `UserPreferenceRepositoryTest`. They change in the RED commit.
- **D4** Where the password comes from:
  a) the environment variable `SPRING_DATASOURCE_PASSWORD`, no default (recommended);
  b) a) plus an optional local file `application-local.properties`, ignored by git; more convenient in an IDE, but the
  password stays in a file in the project folder.

## Test classes
- `config/PostgresConnectionTest`: database without DMY (D1); the RED is the failing start of the Spring tests.
  With MDY the first birth date of V15 is rejected, so a successful start also proves the right order of day and month.
- `config/AuthMigrationTest` (new, `@SpringBootTest` + `JdbcTemplate`): shouldSeedUserHeightsInCentimetres, shouldStorePreferenceValuesInUpperCase,
  shouldRejectUnknownMeasurementSystem, shouldRejectUnknownEnergyUnit
- `diary/api/service/DiaryServiceRoundTripTest`: shouldInsertHealthMetricForSeededUser (BMI of 1.68 m)
- `auth/internal/repository/UserPreferenceRepositoryTest`: shouldReadSeededUserPreferences
- `config/LocalizationMigrationTest`: shouldFixTyposInSeedTranslations
- `config/ApplicationPropertiesTest` (new, no Spring context): shouldNotContainDatabasePassword

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for CONFIG date style of migrations - #71` (finding 5, D1)
2. `RED/GREEN test condition for AUTH seed user heights - #71` (finding 4)
3. `RED/GREEN test condition for AUTH preference values - #71` (finding 18, D2, D3)
4. `RED/GREEN test condition for LOCALIZATION seed typos - #71` (finding 36)
5. `RED/GREEN test condition for CONFIG database password - #71` (finding 19, D4). The last GREEN commit carries
   `- closes #71` and the README section.
6. `RED/GREEN test condition for CONFIG date style after migrations - #71` (automated review, run 1):
   `MigrationDateStyleTest` migrates an empty database over one connection, which must keep its own date style.

Manual check at the end: start the application on an empty PostgreSQL with default settings, with and without the
environment variable.

Replacing the seed users is issue #78; new tests here do not depend on their names.

Then the full suite, the automated review and the pull request.
