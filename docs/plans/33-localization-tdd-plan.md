# Localization module TDD plan

Issues: #17 (repository layer), #33 (migration and service layer)
Status: plan approved on 2026-12-11. Baseline: master `d3ad498`.

Order of work: Step 0 (CLAUDE.md) -> Step 0b (test move) -> 1. Migration -> 2. Repository -> 3. Service.
Every RED and every GREEN step ends with a commit (see "Commit sequence").

## Decisions

1. The localization module has no audit columns (created, created_by, updated, updated_by)
   and no version field. This is intentional.
2. Service method naming: `list...` (listing without parameters), `find...` (single item by
   oid or primary key), `retrieve...` (data related to a given value).
3. Decisions 1 and 2 are recorded in CLAUDE.md (Step 0).
4. Localization services are read-only for now (no insert, update or delete).
5. The cases of the old `TranslationServiceImplTest` (really a repository test) move to
   `TranslationRepositoryTest` before the migration step (Step 0b, #17).
6. `LocaleService.isValidLocale(String localeId)` returns true when the locale exists and is active.
   The auth module will use it to validate `localeId`.
7. Localization service implementations get `@Service` and `@Transactional(readOnly = true)`.
8. `TranslationMapper` becomes a MapStruct mapper (`toDto`) with a small `TranslationMapperTest`.
9. If a translation is missing, the service falls back one level to the locale's
   `fallback_locale_id`. Fallback of `en` and `de` is `tr`; `tr` has no fallback.
10. Two migrations in #33: `V23` renames the locale columns to `locale_id`;
    `V24__fix_localization_seed_data.sql` fixes the V12 seed data and sets the fallbacks.
11. The cross-schema foreign key test covers the localization and auth schemas only.
    The remaining cross-schema foreign keys in diary are removed in #8; the test is widened then.
12. Turkish "Meyva" is corrected to "Meyve" in V24.

## Step 0: CLAUDE.md additions (#33)

Add the sections "Localization module: no audit or version fields", "Service method naming"
and "Plans". No tests.

## Step 0b: move the old test (#17, refactor)

- New: `src/test/java/com/vyctus/localization/internal/repository/TranslationRepositoryTest.java`
  - `shouldFindTranslationByKeyAndLocale` (from `shouldFindTranslationByKeyAndLocale`)
  - `shouldReturnEmptyWhenTranslationDoesNotExist` (from `testFindByOid`)
- Delete: `src/test/java/com/vyctus/localization/api/service/impl/TranslationServiceImplTest.java`
- Behavior does not change; all tests stay green.

## 1. Migration layer (#33)

Test class: `src/test/java/com/vyctus/config/LocalizationMigrationTest.java`
(`@SpringBootTest` + `@Import(PostgresTestConfiguration.class)` + `JdbcTemplate` on information_schema,
template: `FlywayMigrationTest`).

### 1a. Rename to locale_id (V23)

Test cases:
- `shouldHaveLocaleIdAsPrimaryKeyOfLocales`
- `shouldHaveFallbackLocaleIdColumnInLocales`
- `shouldHaveLocaleIdColumnInTranslations`
- `shouldHaveLocaleIdColumnInUserPreferences`
- `shouldNotHaveOldLocaleColumns`
- `shouldKeepFallbackLocaleForeignKeyOnLocaleId`
- `shouldKeepTranslationsForeignKeyToLocales`
- `shouldKeepUserPreferencesUniqueConstraintOnUserOidAndLocaleId`
- `shouldKeepSeededLocalesAndTranslations`
- `shouldNotHaveCrossSchemaForeignKeysInLocalizationAndAuth`

Production changes:
- `V23__rename_locale_columns_to_locale_id.sql`:
  - `localization.locales.locale` -> `locale_id`
  - `localization.locales.fallback_locale` -> `fallback_locale_id`
  - `localization.translations.locale` -> `locale_id`
  - `auth.user_preferences.locale` -> `locale_id`
- Because of `ddl-auto=validate`, in the same GREEN step:
  - `Locale`: `locale` -> `localeId` (`locale_id`), `fallbackLocale` -> `fallbackLocaleId` (`fallback_locale_id`)
  - `TranslationId`: `locale` -> `localeId` (`locale_id`)
  - `Translation`: `@MapsId("localeId")`, `@JoinColumn(name = "locale_id")`
  - `UserPreference`: `@Column(name = "locale_id")`,
    `@UniqueConstraint(columnNames = { "user_oid", "locale_id" })`
  - `LocaleDTO`, `TranslationDTO`: `localeId`, `fallbackLocaleId`; `TranslationMapper` accordingly

### 1b. Seed data fixes (V24)

Test cases:
- `shouldUseFoodCategoryNamesAsTranslationKeys`
  (FRUITS, VEGETABLES, EGGS and their DESCR_ keys exist; FRUIT, VEGETABLE, EGG do not)
- `shouldHaveTranslationsInAllLocalesForReferenceDataKeys`
  (every name and description key of meal_types, units, preparation_states and
  food_categories has an en, tr and de translation)
- `shouldHaveCorrectedTranslationTexts`
  (en BOILED = Boiled, en DESCR_OILS_FATS = Olive oil, butter, sunflower oil,
  de VEGETABLES = Gemüse, tr FRUITS = Meyve)
- `shouldSetTurkishAsFallbackForEnglishAndGerman` (en -> tr, de -> tr, tr has none)

Production changes:
- `V24__fix_localization_seed_data.sql`: `UPDATE` statements for the keys
  (FRUIT -> FRUITS, VEGETABLE -> VEGETABLES, EGG -> EGGS and the DESCR_ keys), the texts above,
  and `UPDATE localization.locales SET fallback_locale_id = 'tr' WHERE locale_id IN ('en', 'de')`.

## 2. Repository layer (#17)

Annotations: `@DataJpaTest`
+ `@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)`
+ `@Import(PostgresTestConfiguration.class)`. Template: `RoleRepositoryTest`.

`src/test/java/com/vyctus/localization/internal/repository/LocaleRepositoryTest.java`
- `shouldFindSeededLocaleById`
- `shouldReturnEmptyWhenLocaleDoesNotExist`
- `shouldListAllSeededLocales`
- `shouldSaveAndFindLocaleWithFallbackLocale`
- `shouldRejectUnknownFallbackLocale`
- `shouldRetrieveActiveLocalesOnly`

`src/test/java/com/vyctus/localization/internal/repository/TranslationRepositoryTest.java`
(in addition to the two cases from Step 0b)
- `shouldFindSeededTranslation` (BREAKFAST / tr -> Kahvaltı)
- `shouldLoadLocaleOfTranslation` (mapping matches the V10 foreign key)
- `shouldRejectTranslationForUnknownLocale`
- `shouldRetrieveTranslationsForLocale`
- `shouldRetrieveTranslationsForKey`

Production changes:
- `LocaleRepository`: `List<Locale> listAllActiveLocales()`
- `TranslationRepository`: `List<Translation> retrieveTranslationsForLocale(String localeId)`,
  `List<Translation> retrieveTranslationsForKey(String key)`
- Repository methods follow the list / find / retrieve naming too; Spring Data cannot derive
  queries from these names, so each one gets an explicit `@Query` (JPQL).
- `Translation`: remove `referencedColumnName = "name"` so the join uses the primary key of
  `locales`, as the V10 foreign key does. If `shouldLoadLocaleOfTranslation` is green on the
  first run, this change is reported as a refactor.
- Refactor: remove `length = 100` from `Translation.translation` (the column is `text`).

## 3. Service layer (#33)

Annotations: `@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks`, no Spring context.
Template: `RoleServiceImplTest`.

`src/test/java/com/vyctus/localization/api/service/impl/LocaleServiceImplTest.java`
- `shouldListAllLocales`
- `shouldReturnEmptyListWhenNoLocalesExist`
- `shouldFindLocaleById`
- `shouldReturnEmptyWhenLocaleDoesNotExist`
- `shouldListActiveLocales`
- `shouldReturnTrueWhenLocaleIsValid`
- `shouldReturnFalseWhenLocaleIsInactive`
- `shouldReturnFalseWhenLocaleDoesNotExist`

`src/test/java/com/vyctus/localization/api/service/impl/TranslationServiceImplTest.java` (new, Mockito)
- `shouldListAllTranslations`
- `shouldFindTranslationByKeyAndLocale`
- `shouldReturnEmptyWhenTranslationDoesNotExist`
- `shouldRetrieveTranslationsForLocale`
- `shouldReturnEmptyListWhenLocaleHasNoTranslations`
- `shouldRetrieveTranslationsForKey`
- `shouldFallBackToFallbackLocaleWhenTranslationIsMissing`
- `shouldReturnEmptyWhenFallbackTranslationIsMissing`
- `shouldReturnEmptyWhenLocaleHasNoFallback`
- `shouldNotFallBackWhenTranslationExists`

`src/test/java/com/vyctus/localization/internal/mapper/TranslationMapperTest.java`
- `shouldMapTranslationToDto`
- `shouldReturnNullWhenTranslationIsNull`

Production changes:
- `LocaleService` (DTOs only): `List<LocaleDTO> listLocales()`,
  `Optional<LocaleDTO> findLocaleById(String localeId)`, `List<LocaleDTO> listActiveLocales()`,
  `boolean isValidLocale(String localeId)`
- `TranslationService` (DTOs only, no entity imports): `List<TranslationDTO> listTranslations()`,
  `Optional<TranslationDTO> findTranslation(String key, String localeId)` (with one-level fallback),
  `List<TranslationDTO> retrieveTranslationsForLocale(String localeId)`,
  `List<TranslationDTO> retrieveTranslationsForKey(String key)`
- `LocaleServiceImpl`: constructor injection of `LocaleRepository` and `LocaleMapper`
- `TranslationServiceImpl`: constructor injection of `TranslationRepository`, `LocaleRepository`
  and `TranslationMapper`
- Both implementations: `@Service`, `@Transactional(readOnly = true)`
- `TranslationMapper`: MapStruct interface, `id.key` -> `key`, `id.localeId` -> `localeId`
- `TranslationDTO`: `@Data @NoArgsConstructor @AllArgsConstructor`

## Out of scope

- Validating `UserPreference.localeId` through `LocaleService` in the auth module
- Cross-schema foreign keys in diary (#8)
- Renaming the existing auth service methods to the list / find / retrieve convention
- Missing `@Mapper` on `UserPreferenceMapper`

## Commit sequence

1. `Add localization, naming and plan rules to CLAUDE.md, add TDD plan - #33`
2. `Move TranslationServiceImplTest cases to TranslationRepositoryTest - #17`
3. `RED test condition for LOCALIZATION migration for locale_id rename - #33`
4. `GREEN test condition for LOCALIZATION migration for locale_id rename - #33`
5. `RED test condition for LOCALIZATION migration for seed data fixes - #33`
6. `GREEN test condition for LOCALIZATION migration for seed data fixes - #33`
7. `RED test condition for LOCALIZATION repository for LocaleRepository - #17`
8. `GREEN test condition for LOCALIZATION repository for LocaleRepository - #17`
9. `RED test condition for LOCALIZATION repository for TranslationRepository - #17`
10. `GREEN test condition for LOCALIZATION repository for TranslationRepository - closes #17`
11. `RED test condition for LOCALIZATION service for LocaleServiceImpl - #33`
12. `GREEN test condition for LOCALIZATION service for LocaleServiceImpl - #33`
13. `RED test condition for LOCALIZATION mapper for TranslationMapper - #33`
14. `GREEN test condition for LOCALIZATION mapper for TranslationMapper - #33`
15. `RED test condition for LOCALIZATION service for TranslationServiceImpl - #33`
16. `GREEN test condition for LOCALIZATION service for TranslationServiceImpl - closes #33`
