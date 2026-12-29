# #75 Introduce a logging convention for all modules

Issue: https://github.com/BaburSomer/vyctus/issues/75

## Findings (master cfc1955)
- Only `MealServiceImpl` logs: `@Slf4j`, two warnings (update ignored, unknown items ignored) and one info (repeated
  items ignored), all from #69. They contain oids only. No other service, listener or shared class logs anything.
- The issue text says that #69 adds only one warning; the accepted decisions of #69 added the other two.
- There is no `System.out`, `printStackTrace` or other logging API in `src/main`, and no logback file. The output is the
  Spring Boot default: console only.
- `application.properties` has one set of levels for every environment: `com.vyctus` debug, Flyway debug and
  `spring.jpa.show-sql=true`. In the full test run 1529 of 2708 log lines are SQL statements.
- **Personal data can reach the log today**, although no service logs it:
  - PostgreSQL adds a `Detail:` line to a constraint error, and Hibernate logs it (`org.hibernate.orm.jdbc.error`, WARN).
    The test run contains lines such as `Detail: Failing row contains (...)` with all values of the row and
    `Detail: Key (user_oid, measurement_time)=(...)`. For `auth.users` this would be name, e-mail and birth date, for
    `diary.health_metrics` the weight.
  - The message of `UsernameAlreadyUsedException` contains the user name, which is generated from first and last name.
    `UserServiceImplTest` (line 595) asserts this.
  - `toString` of `User`, `UserDTO`, `HealthMetric`, `HealthMetricDTO`, `Meal` and `MealDTO` prints names, e-mail, birth
    date, height, weight, BMI and notes. One `log.info("... {}", dto)` would write all of it.
- There is no web layer yet, so nothing catches the exceptions of the services in one place.
- Log output is already tested in `DiaryServiceRoundTripTest` with `OutputCaptureExtension`.

## Proposed design
- **Logger:** `@Slf4j`, placeholders (`{}`) instead of string concatenation, messages in English.
- **Levels:**

  | Level | Used for | Example |
  |---|---|---|
  | ERROR | a technical failure that somebody must look at, always with the exception | none today |
  | WARN | input that is ignored or not applied although the call succeeds | `Meal {} is not updated: ...` (exists) |
  | INFO | an executed change: insert, update, patch, delete, disable, role assigned or removed; harmless ignored input | `User {} deleted` |
  | DEBUG | details for development, e.g. SQL statements | |

- **Log or throw, never both:** a service that rejects input throws and does not log. The place that catches the
  exception (later the web layer) logs it once. Reading methods and calls that change nothing (e.g. an unknown oid) do
  not log.
- An INFO line is written after the repository call, inside the transaction. If the commit fails afterwards, the line
  stays in the log although the change was rolled back; the error follows it.
- **Personal data:** a message contains oids, keys, field names and counts only. Never names, user names, e-mail, birth
  date, height, weight, BMI or notes, and never a whole DTO or entity.

## Decisions (open)
- **D1 Logger:** Lombok `@Slf4j` (recommended: already used, no boilerplate), or a hand-written SLF4J logger field.
- **D2 What is logged:** the level table and "log or throw, never both" (recommended), or additionally a WARN in the
  service for every rejected input (the same problem then appears twice as soon as there is a web layer), or only WARN and
  ERROR without the INFO line per change (less output, but no trace of who was deleted or changed when).
- **D3 Personal data:** the rule plus technical protection (recommended), or only the rule in CLAUDE.md. Protection means:
  1. `logServerErrorDetail=false` for the PostgreSQL driver: the `Detail:` line disappears, the constraint name stays.
  2. `@ToString.Exclude` on the personal fields listed under Findings, in entities and DTOs.
  3. `UsernameAlreadyUsedException` no longer contains the user name. This changes the assertion in
     `UserServiceImplTest` line 595, an existing test, so it needs this approval.
- **D4 Output per environment:** safe default plus a `dev` profile (recommended). Default: `com.vyctus` info, no SQL, no
  Flyway debug. `application-dev.properties`: `com.vyctus` debug, SQL through the logger `org.hibernate.SQL` instead of
  `show-sql`, Flyway debug. To see today's output locally, the run configuration needs `SPRING_PROFILES_ACTIVE=dev`.
  Alternative: keep today's detailed default and add a `prod` profile; if that profile is forgotten, the server logs too
  much. In both cases console only and the Spring Boot format; a log file is decided when there is a server.
- **D5 Tests:** every WARN and INFO line has a test for level and oid with `OutputCaptureExtension` (recommended, as in
  #69), or only WARN lines are tested.
- **D6 ArchUnit:** two rules (recommended): no `System.out`, `System.err`, `printStackTrace` or `java.util.logging`; and a
  logger field is `private static final`, of type SLF4J `Logger` and named `log` (what `@Slf4j` generates). Personal data
  in a message cannot be found by ArchUnit; D3 covers it. Alternative: no rule, only CLAUDE.md.

## Tests and production changes
| Layer | Test class | Cases |
|---|---|---|
| Architecture | `ArchitectureRulesTest`, `ArchitectureTest` | good and bad fixture for each of the two rules; applied to the production classes |
| Configuration | `config/LoggingConfigurationTest` (new) | default levels without SQL; `dev` profile levels; a unique violation on `auth.users.email` logs the constraint name but not the e-mail |
| Personal data | `common/PersonalDataToStringTest` (new), `UserServiceImplTest` | `toString` of the six classes contains the oid but no personal value; message of `UsernameAlreadyUsedException` |
| auth services | `UserServiceImplTest`, `RoleServiceImplTest`, `UserPreferenceServiceImplTest` | one INFO line with oid per change; no line for an unknown oid or a rejected input |
| diary services | `MealServiceImplTest`, `HealthMetricServiceImplTest`, `UserDeletedListenerTest` | as above; the existing three lines of `MealServiceImpl` stay as they are |
| nutrition services | `FoodServiceImplTest` | as above, also for `disableByOid` |

localization and the read-only nutrition services change nothing at runtime, so they get no logger. No migration.

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for ARCHITECTURE logging rules - #75`
2. `RED/GREEN test condition for CONFIG log levels and database error details - #75`
3. `RED/GREEN test condition for AUTH and DIARY personal data in toString and messages - #75`
4. `RED/GREEN test condition for AUTH change logging - #75`
5. `RED/GREEN test condition for DIARY change logging - #75`
6. `RED/GREEN test condition for NUTRITION change logging - #75`
7. `Document logging rules in CLAUDE.md and README - closes #75` (new section "Logging"; README: `dev` profile)
