/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;

import jakarta.persistence.EntityListeners;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class AuditedEntitiesTest {

	@Autowired
	private EntityManager em;

	@Test
	void shouldFindAllEntitiesWithAuditFields() {
		assertThat(auditedEntities()).extracting(Class::getSimpleName).containsExactlyInAnyOrder(
				"User", "Role", "UserRole", "UserPreference",
				"Meal", "MealItem", "HealthMetric",
				"Food", "FoodNutritionProfile", "FoodUnitConversion",
				"Recipe", "RecipeIngredient");
	}

	@Test
	void shouldImplementAuditableInEveryEntityWithAuditFields() {
		assertThat(auditedEntities()).allSatisfy(entity -> assertThat(Auditable.class).isAssignableFrom(entity));
	}

	@Test
	void shouldRegisterAuditFieldsListenerOnEveryEntityWithAuditFields() {
		assertThat(auditedEntities()).allSatisfy(entity -> {
			EntityListeners listeners = entity.getAnnotation(EntityListeners.class);
			assertThat(listeners).as("@EntityListeners on %s", entity.getSimpleName()).isNotNull();
			assertThat(Arrays.asList(listeners.value())).contains(AuditFieldsListener.class);
		});
	}

	private List<Class<?>> auditedEntities() {
		return em.getMetamodel().getEntities().stream()
				.filter(AuditedEntitiesTest::hasCreatedBy)
				.<Class<?>>map(EntityType::getJavaType)
				.toList();
	}

	private static boolean hasCreatedBy(EntityType<?> entity) {
		return entity.getAttributes().stream().anyMatch(attribute -> attribute.getName().equals("createdBy"));
	}

}
