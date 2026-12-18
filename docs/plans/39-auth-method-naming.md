# #39 Rename AUTH service and repository methods to list / find / retrieve

Follow-up of #33. Pure refactoring: behaviour does not change.
Rule: CLAUDE.md, section "Service method naming".

## Decisions

1. Only read methods are renamed. `insert`, `update`, `deleteByOid` and `patchByOid`
   are write operations outside the naming rule and keep their names.
2. Test method names follow the new production names.
3. The repository method gets an explicit JPQL `@Query` (CLAUDE.md rule for
   list/find/retrieve repository methods).
4. Each layer is one RED and one GREEN commit. RED renames the calls and names in the
   tests only, so the test sources no longer compile ("cannot find symbol").
   GREEN renames the production methods; no test is touched in GREEN.

## 1. Repository (#39)

| Old | New |
|-----|-----|
| `UserPreferenceRepository.findByUser_Oid(UUID)` | `retrieveUserPreferencesForUser(UUID userOid)` |

`@Query("SELECT up FROM UserPreference up WHERE up.user.oid = :userOid")` with `@Param("userOid")`.

Tests (RED):
- `UserPreferenceRepositoryTest.shouldFindUserPreferencesByUserOid`
  -> `shouldRetrieveUserPreferencesForUser`, call `repo.retrieveUserPreferencesForUser(...)`
- `UserPreferenceServiceImplTest`: mocks/verifies of `repo.findByUser_Oid`
  -> `repo.retrieveUserPreferencesForUser`

Production (GREEN): `UserPreferenceRepository`, `UserPreferenceServiceImpl` (call site).

## 2. Services (#39)

| Old | New |
|-----|-----|
| `RoleService.getRoleByOid` | `findRoleByOid` |
| `RoleService.listUsersForRole` | `retrieveUsersForRole` |
| `UserService.getUserByOid` | `findUserByOid` |
| `UserService.listRolesForUser` | `retrieveRolesForUser` |
| `UserPreferenceService.getUserPreferenceByOid` | `findUserPreferenceByOid` |
| `UserPreferenceService.listUserPreferencesForUser` | `retrieveUserPreferencesForUser` |

Test method renames (RED):
- `RoleServiceImplTest.shouldListUsersForRole` -> `shouldRetrieveUsersForRole`
- `UserServiceImplTest.shouldListRolesForUser` -> `shouldRetrieveRolesForUser`
- `UserPreferenceServiceImplTest.shouldListUserPreferencesForUser` -> `shouldRetrieveUserPreferencesForUser`
- `shouldFindRoleByOid`, `shouldFindUserByOid`, `shouldFindUserPreferenceByOid` already match.
- All calls of the old names in the three service tests are renamed.

Production (GREEN): the three service interfaces and their implementations.

## Commit sequence

1. `RED test condition for AUTH repository for retrieveUserPreferencesForUser - #39`
2. `GREEN test condition for AUTH repository for retrieveUserPreferencesForUser - #39`
3. `RED test condition for AUTH service for list/find/retrieve method names - #39`
4. `GREEN test condition for AUTH service for list/find/retrieve method names - closes #39`
