# Audit fields created_by and updated_by (#54)

Status: decisions made 2026-12-24 (D10 of #34, mechanism chosen by the user).
Blocks: #34.

## Problem
`created_by` is NOT NULL in every audited table and `createdBy` has `@NotBlank` in the entities, but no DTO carries
it and no service sets it. Every real insert through an api service fails validation; the service unit tests mock the
repositories, so nothing showed it. `updated_by` is never set either.

## Decisions
- A1 Own JPA entity listener `AuditFieldsListener` (not Spring Data JPA auditing, which always overwrites
  `createdBy` and would change the existing repository tests).
- A2 `@PrePersist`: set `createdBy` to the current auditor when it is null or blank.
  `@PreUpdate`: set `updatedBy` to the current auditor when it is null or blank. A value set explicitly (tests, Flyway
  seed data) is kept. When authentication exists, revisit A2 so that every update records the real user.
- A3 Current auditor: Spring Data `AuditorAware<String>` bean `SystemAuditorAware` returning `system`. The listener
  falls back to `system` when no bean is available (e.g. @DataJpaTest slices).
- A4 Audited entities implement `Auditable` (getCreatedBy, setCreatedBy, getUpdatedBy, setUpdatedBy) and carry
  `@EntityListeners(AuditFieldsListener.class)`: User, Role, UserRole, UserPreference, Meal, MealItem, HealthMetric,
  Food, FoodNutritionProfile, FoodUnitConversion, Recipe, RecipeIngredient.
- A5 Shared code lives in `com.vyctus.common` (new package, not a module, no schema): `com.vyctus.common.audit`.

## Disabled tests
- `NutritionEntityPersistenceTest.shouldRejectFoodUnitConversionWithoutCreatedBy` (#42) is `@Disabled` with a comment
  (user, 2026-12-24): its expectation contradicts A2. Re-enable or remove when A2 changes.

## Tests
1. `common/audit/AuditFieldsListenerTest` (Mockito, no Spring): createdBy set when null / blank, kept when set,
   updatedBy set when null, kept when set, auditor from AuditorAware, fallback to `system` when no bean or empty,
   non-Auditable entities ignored.
2. `common/audit/AuditedEntitiesTest` (@DataJpaTest, JPA metamodel): every entity with a `createdBy` attribute
   implements Auditable and has the listener.
   `common/audit/AuditFieldsServiceIntegrationTest` (@SpringBootTest + Testcontainers, real services):
   RoleService.insert sets created_by `system`, RoleService.update sets updated_by `system`,
   MealService.insert sets created_by `system` on the meal and its items.

## Steps (each RED and GREEN a separate commit)
1. RED listener test -> GREEN Auditable, AuditFieldsListener, SystemAuditorAware.
2. RED metamodel + service integration tests -> GREEN annotate the 12 entities, CLAUDE.md "Audit fields" - closes #54.
