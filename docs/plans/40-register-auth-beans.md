# Register AUTH mappers and services as Spring beans

Issue: #40 (follow-up of #33)
Status: proposed on 2026-12-18. Baseline: master `5e5386d`.

## Decisions

1. `UserPreferenceMapper` becomes a MapStruct mapper (`@Mapper(componentModel = "spring")`).
   `toDto` maps `user.oid` to `userOid`; `toEntity` maps `userOid` to a `User` reference that only
   carries the oid (Hibernate uses it as the foreign key; no extra query, no cascade).
2. `RoleServiceImpl`, `UserServiceImpl` and `UserPreferenceServiceImpl` get `@Service` and a
   class-level `@Transactional` (they also write, unlike the read-only localization services).
3. Bean registration is proven by a small `@SpringBootTest` that injects the three auth services.

## 1. Mapper (#40)

Test class: `src/test/java/com/vyctus/auth/internal/mapper/UserPreferenceMapperTest.java`
(plain JUnit, `Mappers.getMapper`, template: `TranslationMapperTest`).

Test cases:
- `shouldMapUserPreferenceToDto`
- `shouldMapDtoToUserPreferenceWithUserReference`
- `shouldReturnNullWhenUserPreferenceIsNull`

Production changes (GREEN):
- `UserPreferenceMapper`: `@Mapper(componentModel = "spring")`,
  `@Mapping(target = "userOid", source = "user.oid")` on `toDto`,
  `@Mapping(target = "user.oid", source = "userOid")` on `toEntity`.

## 2. Service beans (#40)

Test class: `src/test/java/com/vyctus/auth/api/service/AuthServiceBeanTest.java`
(`@SpringBootTest` + `@Import(PostgresTestConfiguration.class)`).

Test cases:
- `shouldProvideRoleServiceBean`
- `shouldProvideUserServiceBean`
- `shouldProvideUserPreferenceServiceBean`

Production changes (GREEN):
- `@Service` and `@Transactional` on `RoleServiceImpl`, `UserServiceImpl`, `UserPreferenceServiceImpl`.

## Commit sequence

1. `RED test condition for AUTH mapper for UserPreferenceMapper - #40`
2. `GREEN test condition for AUTH mapper for UserPreferenceMapper - #40`
3. `RED test condition for AUTH service for bean registration - #40`
4. `GREEN test condition for AUTH service for bean registration - closes #40`
