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
  | DEBUG | entering and exiting a method (D2), SQL statements | `entering findUserByOid` |

- **Log or throw, never both:** a service that rejects input throws and does not log. The place that catches the
  exception (later the web layer) logs it once. Reading methods and calls that change nothing (e.g. an unknown oid) do
  not log.
- An INFO line is written after the flush, inside the transaction. If the commit fails afterwards, the line
  stays in the log although the change was rolled back; the error follows it.
- **Personal data:** a message contains oids, keys, field names and counts only. Never names, user names, e-mail, birth
  date, height, weight, BMI or notes, and never a whole DTO or entity.

## Decisions (accepted 2026-12-29)
All as recommended; D2 was extended and D4 confirmed by the owner.
- **D1 Logger:** Lombok `@Slf4j`.
- **D2 What is logged:** the level table and "log or throw, never both". Added by the owner: every service, controller and
  listener method logs `entering <method>` and `exiting <method>` at DEBUG.
  - Implemented by one aspect, `com.vyctus.common.logging.MethodLoggingAspect`, instead of two lines in each method: no
    method can be forgotten, new controllers are covered automatically, and "exiting" is also logged when the method throws
    (`exiting <method> with UnknownUserException`). Spring AOP is already on the classpath (data-jpa starter).
  - Parameters, results and exception messages are not part of the line (D3). The logger is the one of the
    implementing class. The aspect runs outside the transaction: for the outermost
    call "exiting" means that the commit is over; a call that joins a transaction exits before the commit.
  - Limit of the aspect: only public calls between beans are seen, not private methods or calls inside the same class.
- **D3 Personal data:** the rule plus technical protection:
  1. `logServerErrorDetail=false` for the PostgreSQL driver: the `Detail:` line disappears, the constraint name stays.
  2. `@ToString.Exclude` on the personal fields listed under Findings, in entities and DTOs.
  3. `UsernameAlreadyUsedException` no longer contains the user name; the assertion in `UserServiceImplTest` line 595
     changes accordingly (approved).
- **D4 Output per environment:** default `com.vyctus` info, no SQL, no Flyway debug. Profile `dev`
  (`application-dev.properties`): `com.vyctus` debug, SQL through the logger `org.hibernate.SQL` instead of `show-sql`,
  Flyway debug. Console only and the Spring Boot format; the log file is #84.
- **D5 Tests:** every WARN and INFO line has a test for level and oid with `OutputCaptureExtension`.
- **D6 ArchUnit:** no `System.out`, `System.err`, `printStackTrace` or `java.util.logging`; a logger field is
  `private static final`, of type SLF4J `Logger` and named `log`.

## Tests and production changes
| Layer | Test class | Cases |
|---|---|---|
| Architecture | `ArchitectureRulesTest`, `ArchitectureTest` | good and bad fixture for each of the two rules; applied to the production classes |
| Configuration | `config/LoggingConfigurationTest` (new) | default levels without SQL; `dev` profile levels; a unique violation on `auth.users.email` logs the constraint name but not the e-mail |
| Method logging | `common/logging/MethodLoggingAspectTest` (new), `common/logging/MethodLoggingWiringTest` (new) | entering and exiting for service, controller and listener; exit by exception without its message; no parameter values; nothing at INFO; the aspect is active in the application |
| Personal data | `common/PersonalDataToStringTest` (new), `UserServiceImplTest` | `toString` of the six classes contains the oid but no personal value; message of `UsernameAlreadyUsedException` |
| auth services | `UserServiceImplTest`, `RoleServiceImplTest`, `UserPreferenceServiceImplTest` | one INFO line with oid per change; no line for an unknown oid or a rejected input |
| diary services | `MealServiceImplTest`, `HealthMetricServiceImplTest`, `UserDeletedListenerTest` | as above; the existing three lines of `MealServiceImpl` stay as they are |
| nutrition services | `FoodServiceImplTest` | as above, also for `disableByOid` |

localization and the read-only nutrition services change nothing at runtime, so they get no logger. No migration.

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for ARCHITECTURE logging rules - #75`
2. `RED/GREEN test condition for CONFIG log levels and database error details - #75`
3. `RED/GREEN test condition for AUTH and DIARY personal data in toString and messages - #75`
4. `RED/GREEN test condition for COMMON entering and exiting methods - #75`
5. `RED/GREEN test condition for AUTH change logging - #75`
6. `RED/GREEN test condition for DIARY change logging - #75`
7. `RED/GREEN test condition for NUTRITION change logging - #75`
8. `Document logging rules in CLAUDE.md and README - closes #75` (new section "Logging"; README: `dev` profile)

Added after the automated review (run 1):

9. `RED/GREEN test condition for AUTH and DIARY changes logged after the flush - #75`: inserts, deletes and role changes
   are flushed before the INFO line, so that a constraint error never follows a success line
10. `RED/GREEN test condition for AUTH and DIARY personal data in builders - #75`: Lombok builders have a `toString` of their own
11. `RED/GREEN test condition for DIARY and NUTRITION calls without a change - #75`: the listener logs the number of deleted
    rows and nothing for 0; disabling a disabled food neither saves nor logs
12. Tests for the two existing lines about ignored meal items; wording in CLAUDE.md, the Javadoc of the aspect and this plan
