# #72 Define deleting users and roles, assigning roles and unique user names

Issue: https://github.com/BaburSomer/vyctus/issues/72
Follow-up of #63 (findings 7, 11, 12 and 13 of [the report](../reviews/2026-12-25-codebase-review.md)).

## Findings (master 83bec18)
Read in the code on 2026-12-29. #63 reproduced them by running; the lines concerned have not changed since. The RED
steps reproduce them again.

| Finding | Today |
|---|---|
| 7 | `UserServiceImpl.deleteByOid` and `RoleServiceImpl.deleteByOid` only call `repo.deleteById`. The foreign keys of `auth.user_roles` and `auth.user_preferences` have no `ON DELETE`, the entities have no cascade: a foreign key violation. |
| 11 | `diary.meals` and `diary.health_metrics` hold `user_oid` without a foreign key (V25, #8). Nothing deletes these rows with the user. No other module stores a user oid. |
| 12 | `UserMapper` fills `UserDTO.roles` when reading. When writing, the roles are dropped silently. `User.addRole` is used by tests only, so only a migration can assign a role. |
| 13 | V2 creates the unique index `idx_users_2 (first_name, last_name)`. The user has no other natural key (no user name, no e-mail). No code depends on unique names. |

Limits for the design:
- `diary` uses the auth api (`UserService`), so `auth` must not call `diary`: that would be a cycle, and the ArchUnit
  rule R2 rejects it.
- There is no authentication yet, so nobody can log in and `created_by` is always "system".

## Proposed design (with the recommended options)
- **Delete a user** (D1, D2): `UserService.deleteByOid` deletes in one transaction: diary data, role assignments,
  preferences, user. It returns false for an unknown oid, as today.
  - `auth` publishes `UserDeletedEvent(UUID userOid)` (new package `auth/api/event`) with Spring's
    `ApplicationEventPublisher`.
  - `diary/internal/listener/UserDeletedListener` receives it with `@EventListener`, so synchronously and in the same
    transaction, and deletes the meals (with their items) and health metrics. An error there rolls everything back.
- **Delete a role** (D3): `RoleService.deleteByOid` throws `RoleInUseException` (`auth/api/exception`) while a user
  has the role. The seeded roles ADMIN and USER get no extra protection.
- **Assign roles** (D4): `UserService.assignRole(UUID userOid, UUID roleOid)` and
  `removeRole(UUID userOid, UUID roleOid)`, both returning a `boolean`: true when something changed, false when the
  user already has the role or does not have it. An unknown user gives `UnknownUserException`, an unknown role the new
  `UnknownRoleException`. The version of the user is not raised, because its row does not change. `UserDTO.roles` stays
  read-only, and the Javadoc of `UserService` says so.
- **What identifies a user** (D5): `V33__add_username_and_email_to_users.sql` drops `idx_users_2`. `auth.users` gets
  - `email`: mandatory and unique without regard to case (unique index on
    `lower(email COLLATE "und-x-icu")`, because `lower('INFO')` is `ınfo` in a database with a Turkish locale), `@Email`, at most 254
    characters;
  - `username`: optional in the DTO. When it is null or blank, the service builds it from first and last name in
    PascalCase (`Ada` + `Lovelace` = `AdaLovelace`), without the middle name;
  - `middle_name`: optional, varchar(50) like the other names.

  - `email` is nullable in the database (D7). `UserService` requires it in insert and update, so an existing user gets one
    with the next update; patch leaves a missing e-mail alone.
  - `username` is unique without regard to case, with the same collation (D6). Both are stored trimmed and in composed
    Unicode form (NFC). A generated name that is taken gets the next free number
    (`AdaLovelace2`), a given name that is taken is rejected. Update and patch keep the stored name when the DTO has
    none; a user without one gets it generated. Existing users have none until their next update or patch.
- CLAUDE.md: module layout gets `api/event` and `internal/listener`; a rule that data of a deleted user is deleted
  through `UserDeletedEvent`. ArchUnit: classes ending in `Event` live in `..api.event..`, with a fixture test.

Known limit: a meal inserted at the very moment its user is deleted can still be left over, because no foreign key
connects the schemas. Two requests that take the same user name or e-mail, or assign the same role, at the same moment,
or that delete a role or user while it gets an assignment:
the second one fails at the constraint with Spring's `DataIntegrityViolationException`. Not solved here.

## Decisions (accepted 2026-12-29)
D1-D4 as recommended. D5: a unique e-mail (option b), plus an optional user name that is generated when it is missing,
plus the missing middle name. D6 as recommended. D7: option b, the column stays empty for existing users.
- **D1** What happens when a user is deleted:
  a) the user is really deleted, with role assignments and preferences (recommended); health data can be erased on
  request, and no query has to filter;
  b) the user is only disabled (`enabled` column); can be undone, but the personal data stays and every query must
  handle disabled users;
  c) both: disabling and deleting. Disabling has no effect until there is a login, so it can also be added then.
- **D2** Diary data of a deleted user (only with D1 a or c):
  a) deleted in the same transaction through the event (recommended);
  b) the deletion is refused while the user has diary data; the caller must delete it first;
  c) kept, as today, without a user.
- **D3** Deleting a role that is assigned:
  a) refused with `RoleInUseException` (recommended); nobody loses rights by accident;
  b) deleted together with its assignments.
- **D4** How a role is assigned:
  a) own methods `assignRole` / `removeRole`, `UserDTO.roles` is read-only (recommended); rights never change as a side
  effect of a profile update;
  b) through `UserDTO.roles` in insert, update and patch; one call, but a DTO without roles would remove all of them.
- **D5** What identifies a user instead of the name:
  a) the oid only; the unique index goes (recommended). A unique e-mail or user name comes with authentication;
  b) a unique e-mail now: new mandatory column, the existing users need values;
  c) name plus birth date unique; rare, but two real people can still collide.
- **D6** Is the user name unique:
  a) yes (recommended); a generated name that is taken gets a number (`AdaLovelace2`), a given name that is taken is
  rejected with an api exception;
  b) no, it is a display name only.
- **D7** E-mail of the existing users:
  a) the migration writes a unique placeholder such as `<oid>@example.invalid` (recommended); no real address gets into
  the public repository;
  b) the column stays nullable for them, only the service requires an e-mail.

## Test classes
- `auth/api/service/impl/UserServiceImplTest` (new mocks for the new constructor arguments; existing cases unchanged):
  shouldPublishUserDeletedEventWhenDeletingUser, shouldNotPublishEventWhenUserIsUnknown, shouldAssignRole,
  shouldReturnFalseWhenUserAlreadyHasRole, shouldRemoveRole, shouldReturnFalseWhenUserDoesNotHaveRole,
  shouldThrowUnknownUserException... and shouldThrowUnknownRoleExceptionWhenAssigningRole
- `auth/api/service/impl/RoleServiceImplTest`: shouldThrowRoleInUseExceptionWhenRoleIsAssigned
- `auth/api/service/UserRoleLifecycleTest` (new, PostgreSQL): shouldDeleteUserWithRolesAndPreferences,
  shouldRejectDeletingAssignedRole, shouldDeleteRoleAfterRemovingAssignment, shouldAssignAndRemoveRole
- `auth/internal/repository`: cases for the new queries on `UserRoleRepository` and `UserPreferenceRepository`
- `diary/api/service/UserDeletionTest` (new, PostgreSQL): shouldDeleteMealsAndHealthMetricsOfDeletedUser,
  shouldKeepDiaryDataOfOtherUsers, shouldKeepUserAndMealsWhenDiaryDeletionFails
- `UserServiceImplTest`, step 9: missing, taken and own e-mail and user name, generated name (PascalCase, next free
  number, fallback `User` for a name without letters), kept name in update and patch
- `auth/api/service/AuthServiceRoundTripTest`: shouldInsertUsersWithSameNameUnderDifferentUsernames,
  shouldRaiseVersionOnceWhenPatchGeneratesUsername
- `auth/internal/repository/UserRepositoryTest`, `auth/internal/mapper/UserMapperTest`: the new fields and queries
- `config/AuthMigrationTest`: shouldAllowUsersWithSameName; nullable e-mail, unique e-mail and user name
  without regard to case
- `architecture/ArchitectureRulesTest`: event placement

`UserRoleRepositoryTest.shouldNotDeleteUserWithExistingRoleAssignments` and the same case for roles stay valid: the
foreign keys do not change, the service deletes the dependent rows first.

## Steps (each RED and GREEN a separate commit)
D1-D4 come first, because they were decided first.
1. `RED/GREEN test condition for AUTH queries for assignments and preferences of a user - #72`
2. `RED/GREEN test condition for AUTH role assignment - #72` (finding 12, D4)
3. `RED/GREEN test condition for AUTH delete assigned role - #72` (finding 7, D3)
4. `RED/GREEN test condition for ARCHITECTURE event placement - #72`
5. `RED/GREEN test condition for AUTH delete user with roles and preferences - #72` (finding 7, D1)
6. `RED/GREEN test condition for DIARY queries to delete data of a user - #72`, then
   `RED/GREEN test condition for DIARY data of deleted user - #72` (finding 11, D2), with the CLAUDE.md changes
7. `RED/GREEN test condition for AUTH user name and e-mail columns - #72` (finding 13, D5-D7): V33, entity
8. `RED/GREEN test condition for AUTH user name and e-mail mapping - #72`: DTO, mapper, repository queries
9. `RED/GREEN test condition for AUTH user name and e-mail rules - #72`: service. Existing tests that insert or update a
   user through the service get an e-mail in their input in the RED commit; their expected results stay. The GREEN
   commit carries `- closes #72`.
10. From the automated review, run 1, a RED/GREEN pair each: `AUTH users of a role in the same transaction`,
    `DIARY bulk deletion of the data of a user`, `ARCHITECTURE listeners`,
    `AUTH composed form of user name and e-mail`; then one `Fix review finding` commit.

Then the full suite, the automated review and the pull request.
