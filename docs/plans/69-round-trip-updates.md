# #69 Fix inserts and round-trip updates through the api services

Issue: https://github.com/BaburSomer/vyctus/issues/69
Follow-up of #63 (findings 1, 2, 3 and 10 of [the report](../reviews/2026-12-25-codebase-review.md)).

## Findings (master 652e9ca)
All reproduced on 2026-12-28 with a throwaway test (not committed): real services, PostgreSQL 15.5,
persistence context flushed and cleared between read and write.

| Finding | Call | Result today |
|---|---|---|
| 1 | insert a user preference for an existing user | `DataIntegrityViolationException`: detached `User` with version null |
| 1 | the same for an unknown user | the same technical exception |
| 2 | find a meal with items, change the notes, `update` | `ConstraintViolationException`: `MealItem.createdBy` is null |
| 2 | `update` with the items of another meal | the same; only the `createdBy` check stops it |
| 3 | find a food with unit conversions, change it, `update` | `ObjectOptimisticLockingFailureException` on `FoodUnitConversion` |
| 10 | insert with an unknown oid (user, role, meal, health metric, food) | `DataIntegrityViolationException`: version null |
| 10 | insert with oid and version of an existing row (the same five) | `ConstraintViolationException`: `createdBy` is null |
| 10 | insert a new meal / food that carries the items / profiles of an existing one | `InvalidDataAccessApiUsageException`: detached entity |

These work today and must keep working: `update` of a meal with only new items (no oid), and the round trip of a food
without conversions.

The last row of finding 10 is not in the report. It is the same cause one level deeper ("copy this meal"), so the fix
covers the children too.

Limits set by the existing tests:
- `RoleMapperTest`, `UserMapperTest` and `FoodUnitConversionMapperTest` expect `toEntity` to map oid and/or version.
  So the services reset these fields; the mappers stay as they are.
- `UserPreferenceMapperTest` expects a `User` with the oid of the DTO. The service replaces it with the loaded user.
- `FoodServiceImplTest` expects `deleteAll(old conversions)` and `saveAll(new conversions)` on update.
- `UserPreferenceServiceImplTest.shouldInsertUserPreference` has no `UserRepository` mock (see D4).

## Proposed design
- **UserPreferenceServiceImpl.insert**: validate the locale, load the user with `UserRepository` (same module), throw
  `UnknownUserException` when it does not exist, set the loaded user on the entity, save.
- **insert of all six services** (user, role, user preference, meal, health metric, food): set oid and version of the
  mapped entity to null before `save`, so that an insert always creates a new row. The same for the version of the
  nutrition profiles and unit conversions, and for oid and version of the meal items.
- **MealServiceImpl.update**: match items by oid within the loaded meal only.
  - oid of an item of this meal: update recipeOid, foodOid, unit, amount, amountSource and calories in place;
    oid, `created` and `createdBy` stay
  - no oid: new item
  - item of the meal that is missing in the DTO: removed
  - unknown oid or oid of another meal: see D3; second use of the same oid: see D7
  - no item left: see D6
- **FoodServiceImpl.saveConversions**: set the version of the mapped conversions to null (used by insert and update).

No migration, no change of a DTO, mapper or service interface signature.

Not in this issue: comparing the version of the DTO with the stored one, and the stale version in the returned DTO
(#70); null items, null amounts and duplicate profiles (#73).

## Decisions (accepted 2026-12-28, D3 changed by the owner)
- **D1** Oid and version in the DTO of an `insert`:
  a) ignore them, the server always creates a new row (recommended); a copy of an existing record works;
  b) reject them with an api exception; a wrong call is visible, but the client must clear the fields, also in the
  children.
- **D2** Preference for an unknown user:
  a) new `auth.api.exception.UnknownUserException`, the same shape as the one in diary (recommended);
  b) no check of our own, the caller gets a technical database exception.
- **D3** (owner, 2026-12-28) `update` of a meal with an item oid that does not belong to this meal:
  - every item of the meal is in the DTO, plus an unknown oid: the unknown item is logged (warn) and ignored, the rest
    of the update is saved;
  - an item of the meal is missing and there is an unknown oid: the whole update is rejected with a new
    `diary.api.exception.UnknownMealItemException`;
  - an item of the meal is missing and there is no unknown oid: the item is removed from the meal, as before (D3.1).
- **D4** `shouldInsertUserPreference` needs a `UserRepository` mock that returns the user, because the service now loads
  it. a) Extend this one existing test in the RED commit of step 1; its assertions stay (recommended);
  b) keep the test unchanged and use `getReferenceById`; then an unknown user cannot be detected (rules out D2 a).
- **D5** Unit conversions on a food `update`:
  a) keep delete and re-insert, only reset the version (recommended, smallest change); `created` and `created_by` of the
  conversions start again on every update, as they do today;
  b) update them in place like the meal items; keeps the audit fields, but changes the existing test
  `shouldUpdateFoodAndMergeProfilesAndReplaceConversions`.
- **D6** (owner, 2026-12-28) A meal has at least one item.
  - `insert` without items (empty or null): new `diary.api.exception.EmptyMealException`, nothing is saved;
  - `update` that would leave the meal without items: logged (warn), nothing is changed, the stored meal is returned.
    D3 goes first: an unknown oid together with a missing item is still rejected.
  - Replaces the existing test `shouldInsertMealWithoutItemsWithZeroTotalCalories`, which expected the opposite.
- **D7** (owner, 2026-12-28) An item oid that is sent twice in an `update`: the first use counts, the others are logged
  (info) and ignored. They do not count as unknown.

## Test classes
Three new integration test classes: `@SpringBootTest`, `@Import(PostgresTestConfiguration.class)`, `@Transactional`, as in
`AuditFieldsServiceIntegrationTest`. `em.flush()` and `em.clear()` between the calls, so that the DTO meets a fresh
persistence context as in a real request. They create their own users (height in cm; the seed users are wrong until #71).

`auth/api/service/AuthServiceRoundTripTest`
- shouldInsertUserPreferenceForExistingUser
- shouldInsertUserWithNewOidWhenDtoCarriesUnknownOid / ...WhenDtoCarriesOidAndVersionOfExistingUser
- the same two for role, and for user preference
- shouldThrowUnknownUserExceptionWhenInsertingUserPreferenceWithoutUserOid (step 7)
- in the "existing" cases the existing row must be unchanged

`diary/api/service/DiaryServiceRoundTripTest`
- shouldUpdateMealReadThroughServiceKeepingItems (same item oids, `created_by` kept)
- shouldChangeItemAndAddNewItemAndRemoveMissingItem (total calories recalculated)
- shouldLogAndIgnoreItemOfAnotherMealWhenAllOwnItemsArePresent (D3; the other meal keeps its item)
- shouldRejectUpdateWithItemOfAnotherMealWhenOwnItemIsMissing (D3; nothing is changed)
- shouldNotInsertMealWithoutItems, shouldLogWarningAndKeepMealWhenUpdateHasNoItems (D6)
- shouldLogRepeatedItemAsInfoAndKeepFirstUse (D7)
- insert with an unknown oid and with the oid of an existing row, for meal (with items) and health metric
- shouldInsertCopyOfMealWithItemsOfExistingMeal

`nutrition/api/service/NutritionServiceRoundTripTest`
- shouldUpdateFoodReadThroughServiceKeepingUnitConversions
- insert with an unknown oid and with the oid of an existing food (profiles and conversions included)
- shouldInsertCopyOfFoodWithProfilesAndConversionsOfExistingFood

Unit tests (Mockito)
- `UserPreferenceServiceImplTest`: shouldThrowUnknownUserExceptionWhenInsertingUserPreferenceForUnknownUser (new);
  shouldInsertUserPreference extended (D4)
- `MealServiceImplTest`: shouldIgnoreUnknownItemOidWhenAllItemsArePresent, shouldIgnoreSecondUseOfSameItemOid,
  shouldThrowUnknownMealItemExceptionWhenItemOidIsUnknownAndItemIsMissing (new, D3);
  shouldThrowEmptyMealExceptionWhenInsertingMealWithoutItems, shouldNotUpdateMealWhenInputHasNoItems,
  shouldNotUpdateMealWithoutItemsWhenAllItemOidsAreUnknown (D6); shouldRemoveMissingItemWhenAnotherItemIsRepeated (D7)

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for AUTH user preference insert - #69` (finding 1, D2, D4)
2. `RED/GREEN test condition for AUTH insert with given oid and version - #69` (finding 10)
3. `RED/GREEN test condition for DIARY meal round-trip update - #69` (finding 2, D3)
4. `RED/GREEN test condition for DIARY insert with given oid and version - #69` (finding 10)
5. `RED/GREEN test condition for NUTRITION food round-trip update - #69` (finding 3, D5)
6. `RED/GREEN test condition for NUTRITION insert with given oid and version - #69` (finding 10).
   The last GREEN commit of the issue carries `- closes #69`
7. `RED/GREEN test condition for AUTH user preference without user oid - #69` (automated review, run 1: a missing user
   oid gives `UnknownUserException` too)
8. `RED/GREEN test condition for DIARY meals without items and repeated items - #69` (D6, D7)

Order of the work: 1, 2, 5, 6, 4, 3, because step 3 waited for D3.1. Then the full suite, the automated review and the pull request.
