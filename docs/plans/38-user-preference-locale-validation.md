# User preference locale validation plan

Issue: #38 (follow-up of #33)
Status: approved on 2026-12-15. Baseline: master `960234a`.

## Decisions

1. `auth.user_preferences.locale_id` has no foreign key (dropped in V21). The auth module validates
   it in its service layer through `LocaleService.isValidLocale` (localization api), never through
   localization repositories or entities.
2. Only `insert` validates the locale. `UserPreference.localeId` is `updatable = false`, and
   `update` / `patchByOid` never change it.
3. An unknown or inactive locale makes `insert` throw `InvalidLocaleException`
   (`com.vyctus.auth.api.exception`, extends `IllegalArgumentException`, message contains the
   locale id). Nothing is saved.
4. Exceptions that callers of an api service must handle live in `<module>/api/exception`
   (added to CLAUDE.md).

## Service layer (#38)

Test class: `src/test/java/com/vyctus/auth/api/service/impl/UserPreferenceServiceImplTest.java`
(Mockito, new `@Mock LocaleService localeService`).

Test cases:
- `shouldInsertUserPreference` (existing, now stubs `isValidLocale("tr")` and verifies the call)
- `shouldThrowInvalidLocaleExceptionWhenInsertingUserPreferenceWithInvalidLocale`

Production changes:
- RED: `InvalidLocaleException` (needed to compile the test)
- GREEN: `UserPreferenceServiceImpl` gets `LocaleService` by constructor injection;
  `insert` calls `isValidLocale(dto.getLocaleId())` before mapping and saving.

## Commit sequence

1. `RED test condition for AUTH service for user preference locale validation - #38`
2. `GREEN test condition for AUTH service for user preference locale validation - closes #38`
