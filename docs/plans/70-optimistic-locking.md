# #70 Enforce optimistic locking and return the current version

Issue: https://github.com/BaburSomer/vyctus/issues/70
Follow-up of #63 (findings 6, 9, 14 and 17 of [the report](../reviews/2026-12-25-codebase-review.md)) and of the two
open review findings of PR #76.

## Findings (master 74d205f)
Reproduced on 2026-12-28 with a throwaway test (not committed): real services, PostgreSQL 15.5, persistence context
flushed and cleared between read and write.

| Finding | Call | Result today |
|---|---|---|
| 6 | two clients read a user; one changes the first name, then the other changes the last name | both accepted; the first name is back to its old value |
| 6 | the same with a meal, the first client adds an item and a note | both accepted; the new item and the note are gone |
| 9 | `update` of a user, role, user preference, health metric or meal | returns version 0, stored is version 1 |
| 14 | roles in a `UserDTO` | `UserMapper` maps the version of the `user_roles` row (read, not run) |
| 17 | change only a unit conversion of a food | the version of the food stays the same |
| 17 (new) | change only a value of a nutrition profile of a food | the version of the food stays the same |
| 17 (new) | change only the amount of a meal item, swap the calories of two items, or add an item with 0 calories | the version of the meal stays the same |

The two "new" rows are not in the report. They have the same cause: Hibernate raises the version only when a column of
the meal or food row itself changes. Without a fix, the version check would miss these changes.

`FoodServiceImpl` already flushes and returns the current version. No service checks the version of the DTO.

## Proposed design
- **`com.vyctus.common.api.exception.StaleVersionException`** extends Spring's `OptimisticLockingFailureException` and
  carries the oid, the given version and the current version (D2).
- **`com.vyctus.common.version.VersionCheck.requireCurrent(oid, given, current)`**: static helper used by all six
  services. Throws when the given version is missing (D1) or is not the current one.
- **`update` and `patchByOid`** of user, role, user preference, meal, health metric (`update` only) and food: load the
  row, check the version before anything else, change, save, flush, map. An unknown oid still returns an empty Optional.
  For a meal the check runs before the item rules D3, D6 and D7 of #69; these stay as they are.
- **Flush**: `repo.save(...)` followed by `repo.flush()`, so that the existing `verify(repo).save(...)` assertions stay.
- **Aggregates** (D3): `update` of a meal or food sets `updated` on the root. The row is then dirty and Hibernate raises
  the version exactly once, also when only children changed. Tried on 2026-12-28: returned and stored version are equal.
- **`UserMapper.userRoleToRoleDto`**: version from `role.version`.
- **Two transactions at the same moment**: both pass the check, then the `@Version` column stops the second one at the
  flush. Spring throws `ObjectOptimisticLockingFailureException`, which has the same supertype as `StaleVersionException`.
  A caller catches `OptimisticLockingFailureException` for both cases.
- The versions of meal items, nutrition profiles and unit conversions in a DTO are not checked: the version of the root
  protects the whole aggregate.

No migration, no change of a DTO or of a service interface signature. The Javadoc of the service interfaces names the
exception. CLAUDE.md gets a short section "Optimistic locking" for later services (recipe, #35).

Not in this issue: `deleteByOid(oid)` and `disableByOid(oid)` carry no version and stay unchecked; `updated_by`
(finding 20).

## Decisions (accepted 2026-12-29, all as recommended)
- **D1** The DTO of an `update` or `patchByOid` has no version:
  a) reject it like an outdated one (recommended); otherwise a client that forgets the version silently overwrites
  changes again;
  b) reject it in `update`, accept it in `patchByOid`;
  c) accept it in both, the check is skipped.
- **D2** Exception for an outdated version:
  a) one shared `StaleVersionException` in `common`, a subtype of Spring's `OptimisticLockingFailureException`
  (recommended); one type to catch for all modules, also for two transactions at the same moment;
  b) an own exception per module, as for `UnknownUserException`; three copies, and the simultaneous case needs a
  translation in every service.
- **D3** Version of a meal or food when only its children change:
  a) every accepted `update` raises it, also one without any change (recommended, small and safe); a client that saves
  without changes makes the copies of others outdated;
  b) only when something really changed; needs a comparison of all fields and children in both services.
- **D4** Existing tests. With D1 a) 32 existing tests (31 counted with a prototype, one in `NutritionServiceBeanTest` read) call `update` or `patchByOid` without a
  version. a) Add the version to their input in the RED commits; no assertion changes (recommended); b) with D1 c) they
  stay as they are.

## Test classes
Unit
- `common/version/VersionCheckTest`: shouldAcceptCurrentVersion, shouldThrowStaleVersionExceptionWhenVersionIsOutdated,
  shouldThrowStaleVersionExceptionWhenVersionIsMissing (message and getters)
- the six `*ServiceImplTest` classes: shouldRejectUpdate/PatchWhenVersionIsMissingOrNotCurrent
  (parameterized: no version, a lower one, a higher one; nothing is changed or saved); existing inputs get a version (D4)
- `UserMapperTest`: shouldMapVersionOfRoleNotOfUserRole; the comment that excluded the version goes

Integration (`AuthServiceRoundTripTest`, `DiaryServiceRoundTripTest`, `NutritionServiceRoundTripTest`)
- per service: shouldReturnStoredVersionAfterUpdate / ...AfterPatch; the returned DTO can be updated again at once
- per service: shouldRejectUpdateFromOutdatedCopy; the newer values are kept
- meal: shouldKeepItemAddedByOtherClientWhenUpdateIsOutdated, shouldRaiseMealVersionOnceWhenOnlyItemChanges
- food: shouldRaiseFoodVersionOnceWhenOnlyConversionChanges,
  shouldRaiseFoodVersionOnceWhenOnlyProfileChanges

`auth/api/service/ConcurrentUpdateTest` (not transactional, two real transactions, removes its own data)
- shouldRejectSecondOfTwoSimultaneousUpdates: an `OptimisticLockingFailureException`, the first change is kept

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for COMMON version check - #70` (D1, D2)
2. `RED/GREEN test condition for AUTH role version in user - #70` (finding 14)
3. `RED/GREEN test condition for AUTH optimistic locking - #70` (findings 6, 9)
4. `RED/GREEN test condition for DIARY optimistic locking - #70` (findings 6, 9, 17 for meals, D3)
5. `RED/GREEN test condition for NUTRITION optimistic locking - #70` (findings 6, 17, D3). The last GREEN commit carries
   `- closes #70` and the CLAUDE.md section.
6. `RED/GREEN test condition for DIARY meal conflict before items - #70` (automated review, run 1): the root is flushed
   before its children are written. Otherwise a new item for a meal that another transaction deletes ends in a
   constraint violation instead of an `OptimisticLockingFailureException` (`MealConcurrentUpdateTest`).
7. `RED/GREEN test condition for NUTRITION food conflict before profiles - #70` (automated review, run 1): the same when
   two transactions add the same profile (`FoodConcurrentUpdateTest`).
8. `RED/GREEN test condition for ARCHITECTURE version check in services - #70` (automated review, run 1): ArchUnit rule
   R7, every `update` and `patchByOid` of a service implementation calls `VersionCheck.requireCurrent`.
9. `RED/GREEN test condition for DIARY outdated meal query - #70` (automated review, run 2): `MealRepository.isOutdated`
   reads the version from the database, not from the loaded entity.
10. `RED/GREEN test condition for DIARY items changed at the same time - #70` (automated review, run 2): the items are
   loaded after the meal, so they can already be those of a newer commit. `update` then threw
   `UnknownMealItemException` instead of an `OptimisticLockingFailureException`; now it asks `isOutdated` after the
   items are loaded (`MealConcurrentUpdateTest`).

Then the full suite, the automated review and the pull request.
