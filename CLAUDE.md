# Vyctus

Modular monolith. Spring Boot 4.1, Java 25, Maven, PostgreSQL 15.5, Flyway,
Spring Data JPA, MapStruct, Lombok, JUnit 5, Mockito, AssertJ, Testcontainers.

## Commands
- All tests: ./mvnw test
- Single test class: ./mvnw test -Dtest=LocaleRepositoryTest
- Docker must be running (Testcontainers).

## Module layout (the auth module is the reference implementation)
- <module>/api/model              DTOs (Lombok @Data)
- <module>/api/service            service interfaces; expose DTOs only, never entities
- <module>/api/service/impl       service implementations, constructor injection
- <module>/internal/entity        JPA entities (Lombok @Builder, @Getter, @Setter)
- <module>/internal/mapper        MapStruct mappers (componentModel = "spring")
- <module>/internal/repository    Spring Data JPA repositories

## TDD rules
- Red-green-refactor. Write the test first, run it, and show that it fails
  for the expected reason before writing production code.
- During the green step, do NOT modify existing tests.
  If a test looks wrong, stop and ask me.
- Write the smallest change that makes the failing test pass.
- After every step, run the related tests and report the result.

## Testing conventions
- Repository tests: @DataJpaTest
  + @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
  + @Import(PostgresTestConfiguration.class). Never use H2.
- Service tests: @ExtendWith(MockitoExtension.class), @Mock + @InjectMocks,
  no Spring context. Use RoleServiceImplTest as the template.
- Migration tests: @SpringBootTest + JdbcTemplate queries against
  information_schema. Use config/FlywayMigrationTest as the template.
- Assertions with AssertJ. Test method names: shouldXxx / shouldXxxWhenYyy.

## Database and Flyway rules
- Never edit an existing V*__*.sql file. Every schema change is a new migration.
- Next version = highest existing version + 1.
  File name: V<n>__<snake_case_description>.sql
- New migrations must work with the seed data already inserted by earlier
  migrations (use defaults or backfill updates for new NOT NULL columns).
- spring.jpa.hibernate.ddl-auto=validate: entities must match the schema exactly.
- One PostgreSQL schema per module (auth, diary, localization, nutrition, recipe).

## Module boundaries in the database
- Foreign keys are allowed only between tables in the SAME schema.
  Never create a foreign key that crosses schemas.
- A reference to another module's data is a plain column without a foreign key
  (e.g. user_oid uuid, locale_id varchar(20)). The owning module validates it in its
  service layer through the other module's api service, never through the other
  module's repository or entities.
- Existing cross-schema foreign keys are removed with new migrations
  (GitHub issue #8). Known ones, all in schema diary:
    diary.meals.user_oid          -> auth.users
    diary.health_metrics.user_oid -> auth.users
    diary.meal_items.recipe_oid   -> recipe.recipes
    diary.meal_items.food_oid     -> nutrition.foods
    diary.meal_items.unit         -> nutrition.units
  (auth.user_preferences -> localization.locales was already dropped in V21.)
- Migration tests must assert that no cross-schema foreign key exists, by querying
  information_schema.table_constraints, key_column_usage and constraint_column_usage.

## Naming: locale_id
- The primary key of localization.locales is locale_id, not locale.
  Every column that holds a locale key is named locale_id,
  or <prefix>_locale_id (e.g. fallback_locale_id).
- Rename with a new migration (ALTER TABLE ... RENAME COLUMN), never by editing
  old migrations. PostgreSQL keeps primary keys, foreign keys, unique constraints
  and indexes on a renamed column.
    localization.locales.locale          -> locale_id
    localization.locales.fallback_locale -> fallback_locale_id
    localization.translations.locale     -> locale_id
    auth.user_preferences.locale         -> locale_id
- Java side: the field is localeId (and fallbackLocaleId) everywhere: entities,
  embedded ids, DTOs, mappers, repository method names and tests
  (Locale, Translation, TranslationId, LocaleDTO, TranslationDTO, TranslationMapper,
  and the @Column and @UniqueConstraint of UserPreference).

## Working agreement
- One layer per task. Small steps.
- Do not run git commit or git push. I review and commit myself.
- Code, comments, test names and messages in English.
- After every red or green step, suggest a commit message (see below).

## Git and GitHub issues
- Repository: https://github.com/BaburSomer/vyctus (default branch: master)
- Every task names its GitHub issue number. Reference it in every commit message.
- Commit message convention:
  RED test condition for <MODULE> <what> - #<issue>
  GREEN test condition for <MODULE> <what> - #<issue>
  Last commit that completes an issue: ... - closes #<issue>