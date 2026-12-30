# Vyctus

Modular monolith. Spring Boot 4.1, Java 25, Maven, PostgreSQL 15.5, Flyway,
Spring Data JPA, MapStruct, Lombok, JUnit 5, Mockito, AssertJ, Testcontainers.

## Commands
- All tests: ./mvnw test
- Single test class: ./mvnw test -Dtest=LocaleRepositoryTest
- Docker must be running (Testcontainers).
- Coverage thresholds (GitHub issues #58 and #67, jacoco:check in pom.xml profile coverage-check): total lines 90 %,
  branches 75 %, every *.api.service.impl package lines 95 %,
  every *.internal.mapper package lines 90 %. A drop below fails ./mvnw test, locally and in CI;
  the check is skipped when -Dtest selects single tests. Changing a threshold is a decision of mine, made in pom.xml.
  On a pull request, CI posts the coverage table and the threshold result as one PR comment, updated on every push.
- Cloud agent sessions (GitHub issues #48 and #85): the environment "Vyctus" runs scripts/cloud-setup.sh
  (JDK 25, Maven cache, postgres image, /etc/mavenrc). Every ./mvnw call reads /etc/mavenrc, which sources
  scripts/cloud-mavenrc.sh: it selects JDK 25 and starts Docker when it is not running. No manual step is needed;
  if Docker dies during a run ("Could not find a valid Docker environment"), run the tests again.
  Outside Maven run bash scripts/ensure-docker.sh and set JAVA_HOME yourself; MAVEN_SKIP_RC=1 skips /etc/mavenrc.
  Repository hooks (.claude/settings.json) do not run in the threads of a Claude project, so do not rely on them.

## Module layout (the auth module is the reference implementation)
- <module>/api/model              DTOs (Lombok @Data)
- <module>/api/service            service interfaces; expose DTOs only, never entities
- <module>/api/service/impl       service implementations, constructor injection
- <module>/api/exception          exceptions thrown by the api services
- <module>/api/event              events that other modules listen to (records named ...Event)
- <module>/internal/entity        JPA entities (Lombok @Builder, @Getter, @Setter)
- <module>/internal/mapper        MapStruct mappers (componentModel = "spring")
- <module>/internal/repository    Spring Data JPA repositories
- <module>/internal/listener      listeners for the events of other modules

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
  Single exception: V15 was changed once to replace its seed users with fictional ones (GitHub issue #78).
- Seed data, tests, documents and issues use fictional people (e.g. Ada Example) or historical ones (Ada Lovelace),
  never the names, birth dates or other data of private persons. The author name in file headers and commits stays.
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
- No cross-schema foreign key exists any more. The former ones were dropped with
  new migrations: auth.user_preferences -> localization.locales in V21, and the
  diary ones in V25 (GitHub issue #8):
    diary.meals.user_oid          -> auth.users
    diary.health_metrics.user_oid -> auth.users
    diary.meal_items.recipe_oid   -> recipe.recipes
    diary.meal_items.food_oid     -> nutrition.foods
    diary.meal_items.unit         -> nutrition.units
  These columns are now plain references, validated in the diary service layer:
  user_oid through auth UserService (UnknownUserException); food_oid, preparation_state,
  unit and recipe_oid through the nutrition and recipe api services (GitHub issue #43).
- Calories of a meal item are calculated by the server. Those of the client are used only when
  the calculation is not possible (MissingNutritionProfileException, UnconvertibleUnitException).
  An unchanged item of an update keeps its stored calories, unless the client sends other ones.
- A service that catches an exception of another module's service: the called method must declare
  it in `noRollbackFor`, otherwise the commit of the caller fails (UnexpectedRollbackException).
- Migration tests must assert that no cross-schema foreign key exists, by querying
  information_schema.table_constraints, key_column_usage and constraint_column_usage.

## Deleting users and roles
- `UserService.deleteByOid` really deletes the user, with role assignments and preferences, and publishes
  `UserDeletedEvent` (auth/api/event) (GitHub issue #72). auth never calls the modules that depend on it.
- A module that stores a user_oid deletes these rows in an `@EventListener` for `UserDeletedEvent`
  (see diary/internal/listener/UserDeletedListener). Not `@TransactionalEventListener` and not `@Async`: the deletion
  must run in the same transaction, so that an error keeps the user and all data.
- A role that is assigned cannot be deleted (RoleInUseException). Roles are assigned only with
  `UserService.assignRole` and `removeRole`; `UserDTO.roles` is read-only.
- First and last name do not identify a user. `username` and `email` are unique without regard to case; every query on
  them uses the expression of the unique index in V33 (`lower(... COLLATE "und-x-icu")`), as a native query, because
  JPQL has no collations.
- `email` is required by UserService only: the column is nullable, because users from before V33 have none.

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

## Localization module: no audit or version fields
- Tables, entities and DTOs in the localization module have no audit columns
  (created, created_by, updated, updated_by) and no version field.
  This is an intentional decision, not a gap. Do not add them, and do not copy
  the audit/version pattern of the auth module into localization.
- Reason: locales and translations are reference data. They are loaded through
  Flyway migrations and are read-only at runtime; their change history lives in
  the migrations themselves.
- If a feature that edits translations at runtime (e.g. an admin UI) is added
  later, add at least version and updated_by with a new migration.

## i18n keys
- A column that holds a translation key (e.g. diary.meal_types.name and description,
  translated in localization.translations) is varchar(50) and UPPER_SNAKE_CASE:
  ^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$ (e.g. BREAKFAST, DESCR_BREAKFAST).
- Enforce it twice: @Size(max = 50) + @Pattern on the entity field, and a CHECK
  constraint in the migration, because reference data is loaded by Flyway and
  does not pass through the services.

## Input validation
- A service checks its input before it changes or saves anything and throws an api exception (GitHub issue #73).
  Numbers: `ValueRange` (com.vyctus.common.validation); missing or out of range -> `InvalidValueException`
  (common.api.exception). An unknown reference, null included, keeps its own exception (UnknownUserException,
  InvalidUnitException, ...).
- The message explains everything: the field, what is wrong and what is allowed, e.g. "Invalid weight: the value is too
  small, it must be between 0.01 and 1000 kg". It never contains personal values such as weight or height.
- A value that must be positive (amount, weight) starts at the smallest value its column can store (e.g. 0.01), so that
  it is not rounded to 0. Values that may be 0 (calories, nutrients) are rounded by the column.
  The entity (@DecimalMin) and a CHECK in the migration enforce the lower limit again.
- A null list in an `update` is never treated as "delete all".

## Audit fields
- Entities with created_by / updated_by implement com.vyctus.common.audit.Auditable and
  carry @EntityListeners(AuditFieldsListener.class) (GitHub issue #54).
- AuditFieldsListener fills createdBy on insert and updatedBy on update with the current
  auditor (AuditorAware bean, "system" until there is authentication) when the field is
  empty; an explicit value is kept. DTOs do not carry createdBy / updatedBy.
- Shared code that belongs to no module lives in com.vyctus.common (no schema).
- AuditedEntitiesTest fails when a new audited entity misses the interface or the listener.

## Optimistic locking
- `update` and `patchByOid` of a versioned entity accept only a DTO with the current version (GitHub issue #70).
  Directly after loading the row call VersionCheck.requireCurrent(oid, dto.getVersion(), entity.getVersion())
  (com.vyctus.common.version); a missing or outdated version throws StaleVersionException.
- Two transactions at the same moment pass this check; the @Version column stops the second one at the flush.
  Callers catch Spring's OptimisticLockingFailureException, the supertype of both exceptions.
- Flush before mapping the result, so that the returned DTO carries the raised version.
- The version of an aggregate root (Meal, Food, Recipe) protects its children, whose own versions are not checked. An accepted
  `update` of an aggregate sets `updated` on the root, so that its version is raised also when only children changed,
  and flushes the root before it writes the children, so that a conflict is found by the version.

## Service method naming
- list...      : returns a list without parameters (e.g. listLocales()).
- find...      : returns a single item for a given oid or primary key
                 (e.g. findRoleByOid(UUID oid), returns Optional<DTO>).
- retrieve...  : returns the data related to a given value
                 (e.g. retrieveTranslationsForLocale(String localeId),
                 retrieveUsersForRole(UUID roleOid)).
- Applies to service interfaces and their implementations, repository interfaces
  and test names. Repository methods with these names need an explicit @Query (JPQL),
  because Spring Data cannot derive a query from them. Inherited JpaRepository
  methods (findById, findAll, save, ...) keep their names.

## Logging
- Logger: Lombok `@Slf4j`, placeholders instead of string concatenation, messages in English (GitHub issue #75).
- ERROR: a technical failure that somebody must look at, always with the exception. WARN: input that is ignored or not
  applied although the call succeeds. INFO: an executed change, one line with the oid (`Meal {} updated`), and harmless
  ignored input. DEBUG: details for development.
- Fields that a service calculates (`MealDTO.totalCalories`, `MealItemDTO.calories`) are not input in this sense: clients
  send back what they read, so an ignored value is documented in the Javadoc and not logged.
- Log or throw, never both: a service that rejects input only throws; the place that catches the exception logs it once.
  Reading methods and calls that find nothing to change (unknown oid, role already assigned, food already disabled) log
  nothing above DEBUG. An accepted `update` or `patchByOid` is logged even when the values are the same.
- Flush before the INFO line, so that a constraint error never follows a line that reports success.
- Entering and exiting of every public service, controller and listener method is logged at DEBUG by
  `MethodLoggingAspect` (com.vyctus.common.logging). Never write these lines by hand.
- A message contains oids, keys, field names and counts only. Never personal data (names, username, e-mail, birth date,
  height, weight, BMI, notes) and never a whole DTO or entity. The same holds for exception messages.
  A new field with personal data gets `@ToString.Exclude` in the entity and the DTO; a class with `@Builder` also
  declares its builder with a `toString` without values (PersonalDataToStringTest).
- Never switch on `logServerErrorDetail` of the PostgreSQL driver or the log category `org.hibernate.orm.jdbc.bind`:
  both write row values into the log.
- Levels: `application.properties` is quiet (com.vyctus INFO); the profile `dev` adds DEBUG, SQL and Flyway details.
- Every WARN and INFO line has a test with `OutputCaptureExtension` and `LogAssertions`.

## Architecture tests
- The architecture rules of this file are ArchUnit rules in
  src/test/java/com/vyctus/architecture/ArchitectureRules (GitHub issue #47): module boundaries
  (other modules only through their api packages), common depends on no module, no cycles between modules,
  api services expose no internal type, placement of entities/repositories/mappers/DTOs/exceptions/events,
  @Service + @Transactional on service impls, @Mapper(componentModel = "spring"), @Query on
  list/find/retrieve repository methods, equals in every DTO (@Data), VersionCheck in update/patchByOid of service impls,
  @EventListener only in internal.listener and in the transaction of the publisher, uniform SLF4J logger field
  (`private static final ... log`), no System.out, System.err, printStackTrace or java.util.logging.
- ArchitectureTest applies them to the production classes; ArchitectureRulesTest proves each rule against
  fixture classes in src/test/java/archfixture (outside com.vyctus, so no Spring or JPA scan sees them).
- A new rule in this file gets an ArchUnit rule (with a fixture test) where it can be expressed as one.

## Plans
- Implementation plans live in docs/plans/, one Markdown file per plan,
  named <issue>-<topic>.md (e.g. docs/plans/33-localization-tdd-plan.md).
- A plan lists the decisions, the test classes and cases per layer, the production
  changes and the commit sequence. Read the plan of the current issue before coding.
- When a decision changes during the work, update the plan in the same commit.

## Working agreement
- One GitHub issue per branch and pull request. Inside the issue: one layer per
  RED/GREEN pair, small steps.
- Before coding, write or update the plan of the issue (see Plans) and get the open
  decisions answered by me. If a new decision comes up during the work, stop and ask.
- Claude works in its own branch claude/<issue>-<topic> (e.g. claude/34-nutrition-services),
  created from the latest master.
- Claude commits every RED step and every GREEN step separately (convention below),
  so the TDD rhythm stays visible in the history. Run the related tests after every
  step and the full suite before every push.
- Claude pushes only to its claude/ branch. Never commit or push to master or to my
  branches, never merge, never force-push or rewrite pushed history.
- Before the pull request is opened, and again after every later fix commit (review or CI fixes), Claude runs
  an automated code review on the branch diff (GitHub issue #50):
  /code-review medium --include-nits origin/master...HEAD (no --comment, nothing is posted on GitHub).
  Pre-existing bugs are not fixed on the issue branch; they belong to issue #63. If the model in use does not
  report CLAUDE.md rule breaks at this level, say so in the PR body.
  Fixes: a bug with a possible test -> plan step + RED/GREEN pair; a bug or rule break that no test can show
  (docs, skills, scripts, naming) -> one "Fix review finding" commit; a finding that stays -> reason in the PR
  body (section "Automated review": command, findings per run, each "fixed in <sha>" or "not fixed: <reason>").
  Stop rule: fix all findings of run 1; from run 2 on fix only "important" findings and list the nits as
  "not fixed: nit after run 1"; at most 3 runs.
- When the issue is done, Claude opens a pull request to master with the plan link,
  the list of RED/GREEN steps, the review result and the test count. CI must be green; Claude fixes
  failures with new commits on the branch. I review the commits and the CI result
  and merge.
- Code, comments, test names and messages in English.

## Skills
- The procedures of this file are project skills in .claude/skills/ (GitHub issue #49):
  issue-plan (branch + plan + open decisions), tdd-red, tdd-green, issue-pr (review, push, PR, CI).
  They hold the steps only; the rules stay in this file. Change a rule here, not in a skill.
- scripts/count-tests.sh sums the Surefire results of the last run (tests, failures, errors, skipped).

## Git and GitHub issues
- Repository: https://github.com/BaburSomer/vyctus (default branch: master)
- Every task names its GitHub issue number. Reference it in every commit message.
- Commit message convention:
  RED test condition for <MODULE> <what> - #<issue>
  GREEN test condition for <MODULE> <what> - #<issue>
  Fix review finding: <what> - #<issue>   (an untested rule break found by the automated review)
  Last commit that completes an issue: ... - closes #<issue>
  When commits follow the closing commit (review or CI fixes), the last of them carries "- closes #<issue>"
  as well (pushed history is never reworded).