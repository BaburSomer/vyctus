# #67 Add mapper tests for low-coverage mappers

Issue: https://github.com/BaburSomer/vyctus/issues/67
Follow-up of #58 (decision D5).

## Findings (master 5dbdcb8, 445 tests)
- Coverage (lines / branches): localization 65.5 / 50.0 (lowest module), auth 91.7 / 79.3, total 92.6 / 83.7.
- `LocaleMapperImpl` 1/19 lines, 0/4 branches: no mapper test, `LocaleServiceImplTest` mocks the mapper.
- `TranslationMapperImpl` 14/16 lines, 4/6 branches: the case "translation without id" is missing.
- `UserMapperImpl` 33/49 lines, 8/16 branches: no mapper test. Missing are the null inputs and the role mapping
  (`userRoleToRoleDto`).
- These two classes hold all missed lines of localization, so their tests bring the module to 100 % lines.
- `UserMapperImpl` can reach 48/49 lines and 15/16 branches: MapStruct also generates a null check for
  `User.userRoles`, which is a final, always initialized set.
- The review of #63 (docs/reviews/2026-12-25-codebase-review.md) lists two open findings on `UserMapper`:
  no. 12 (`UserDTO.roles` is ignored by `toEntity`) and no. 14 (a role in `UserDTO` carries the version of the
  `user_roles` row). Both are visible in the code these tests call.

## Proposed design
Tests and one build rule, no change in `src/main`. Plain unit tests as in `UserPreferenceMapperTest`:
`Mappers.getMapper(...)`, no Spring context, AssertJ.

### Localization
`LocaleMapperTest` (new)
- shouldMapLocaleToDto (all 5 fields, with a fallback locale, active = true)
- shouldMapLocaleToDtoWhenFallbackIsMissing
- shouldMapDtoToLocale (all 5 fields)
- shouldReturnNullWhenLocaleIsNull (both directions)

`TranslationMapperTest` (existing, one case added, existing cases unchanged)
- shouldMapTranslationToDtoWhenIdIsNull (key and localeId are null, the text is kept)

### Auth
`UserMapperTest` (new)
- shouldMapUserToDto (all fields, no roles gives an empty set)
- shouldMapUserToDtoWithRoles (two roles: oid, name and description of each)
- shouldMapDtoToUser (all fields; created, createdBy, updated and updatedBy stay null)
- shouldMapUserRoleToRoleDtoWhenRoleIsMissing (oid, name and description are null)
- shouldReturnNullWhenInputIsNull (all three methods)

`RoleMapperTest` (new, D3)
- shouldMapRoleToDto (all fields)
- shouldMapDtoToRole (all fields; created, createdBy, updated and updatedBy stay null)
- shouldReturnNullWhenRoleIsNull (both directions)

### Build
`pom.xml`: one more PACKAGE rule in the profile `coverage-check` (D1 a), documented in CLAUDE.md and README.

## Decisions (accepted 2026-12-28)
Accepted as recommended: D1 a), D2 (both findings stay out, the tests do not assert them), D3 (`RoleMapperTest` is added).

### Options as proposed
- D1 Threshold for the mappers (`jacoco:check` in pom.xml, profile `coverage-check`):
  - a) one rule for the mapper packages, `com.vyctus.*.internal.mapper` lines >= 90 % (recommended: the gaps of this
    issue were all in mappers, it is one more PACKAGE rule next to the service rule, and it covers new modules such as
    recipe without a change). Expected after this issue: localization 100, diary 97.3, auth 96.9, nutrition 95.2.
  - b) no new threshold, only the tests.
  - c) a line threshold per module. JaCoCo has no "module" element, so this needs one `check` execution per module,
    and a new module is not checked until it is added.
- D2 Findings 12 and 14 of the #63 review stay out of #67 (recommended): the tests do not assert the version of a
  mapped role or the roles after `toEntity`, so they do not fix today's wrong behaviour in place. Or fix them here,
  as RED/GREEN pairs.
- D3 Add `RoleMapperTest` as well (recommended: `RoleMapper` is the only other mapper without its own test, 15/17
  lines; the issue does not name it): shouldMapRoleToDto, shouldMapDtoToRole, shouldReturnNullWhenRoleIsNull.
  Or keep to the three mappers of the issue.

## Testing
The tests cover existing code, so there is no RED step (precedent: D6 of #58). A test that fails unexpectedly shows a
bug: stop and ask.
Verification: full `./mvnw test` green, and localization above 95 % lines in `target/site/jacoco/jacoco.csv`.
For D1 a): the build fails with the JaCoCo message when the minimum is set above today's value (temporary, not committed).

## Commit sequence
1. Add mapper tests plan - #67
2. Add missing mapper tests for localization - #67
3. Add missing mapper tests for auth - #67
4. Add coverage threshold for mapper packages - closes #67 (pom.xml, CLAUDE.md, README; only with D1 a or c,
   otherwise commit 3 closes the issue)
5. Review fixes ("Fix review finding: ..."), the last one with "- closes #67"
