/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;

import jakarta.validation.ConstraintViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class RecipeEntityPersistenceTest {

	@Autowired
	private TestEntityManager em;

	@Test
	void shouldPersistRecipeWithIngredients() {
		UUID lentils = UUID.randomUUID();
		Recipe recipe = newRecipe();
		recipe.addIngredient(newIngredient(lentils, 0, "250.25"));

		UUID oid = em.persistAndFlush(recipe).getOid();
		em.clear();

		Recipe found = em.find(Recipe.class, oid);
		assertThat(found.getName()).isEqualTo("Lentil soup");
		assertThat(found.getDescription()).hasSize(200);
		assertThat(found.getServings()).isEqualTo(4);
		assertThat(found.getYieldAmount()).isEqualByComparingTo("1200.50");
		assertThat(found.getYieldUnit()).isEqualTo("GRAM");
		assertThat(found.isEnabled()).isTrue();
		assertThat(found.getCreated()).isNotNull();
		assertThat(found.getCreatedBy()).isEqualTo("system");
		assertThat(found.getVersion()).isZero();
		assertThat(found.getIngredients()).singleElement().satisfies(ingredient -> {
			assertThat(ingredient.getOid()).isNotNull();
			assertThat(ingredient.getRecipe()).isSameAs(found);
			assertThat(ingredient.getFoodOid()).isEqualTo(lentils);
			assertThat(ingredient.getPreparationState()).isEqualTo("RAW");
			assertThat(ingredient.getUnit()).isEqualTo("GRAM");
			assertThat(ingredient.getAmount()).isEqualByComparingTo("250.25");
			assertThat(ingredient.getCreated()).isNotNull();
			assertThat(ingredient.getVersion()).isZero();
		});
	}

	@Test
	void shouldPersistRecipeWithoutYield() {
		Recipe recipe = newRecipe();
		recipe.setYieldAmount(null);
		recipe.setYieldUnit(null);

		assertThat(em.persistFlushFind(recipe).getYieldUnit()).isNull();
	}

	@Test
	void shouldReadIngredientsInOrderOfPosition() {
		Recipe recipe = newRecipe();
		UUID butter = UUID.randomUUID();
		recipe.addIngredient(newIngredient(butter, 2, "20"));
		recipe.addIngredient(newIngredient(UUID.randomUUID(), 1, "250"));
		recipe.addIngredient(newIngredient(butter, 0, "50"));
		UUID oid = em.persistAndFlush(recipe).getOid();
		em.clear();

		assertThat(em.find(Recipe.class, oid).getIngredients()).extracting(RecipeIngredient::getPosition)
				.containsExactly(0, 1, 2);
	}

	@Test
	void shouldRemoveIngredientFromRecipe() {
		Recipe recipe = newRecipe();
		recipe.addIngredient(newIngredient(UUID.randomUUID(), 0, "50"));
		recipe.addIngredient(newIngredient(UUID.randomUUID(), 1, "250"));
		UUID oid = em.persistAndFlush(recipe).getOid();

		RecipeIngredient first = recipe.getIngredients().get(0);
		recipe.removeIngredient(first);
		em.flush();
		em.clear();

		assertThat(first.getRecipe()).isNull();
		assertThat(em.find(Recipe.class, oid).getIngredients()).extracting(RecipeIngredient::getPosition)
				.containsExactly(1);
	}

	@ParameterizedTest
	@MethodSource("invalidRecipeValues")
	void shouldRejectInvalidRecipe(Consumer<Recipe> change) {
		Recipe recipe = newRecipe();
		change.accept(recipe);

		assertThatThrownBy(() -> em.persistAndFlush(recipe)).isInstanceOf(ConstraintViolationException.class);
	}

	static Stream<Consumer<Recipe>> invalidRecipeValues() {
		return Stream.of(
				recipe -> recipe.setName(null),
				recipe -> recipe.setName(" "),
				recipe -> recipe.setName("x".repeat(101)),
				recipe -> recipe.setServings(null),
				recipe -> recipe.setServings(0),
				recipe -> recipe.setYieldAmount(new BigDecimal("0.004")),
				recipe -> recipe.setYieldUnit("gram"),
				recipe -> recipe.setYieldUnit("U".repeat(51)),
				recipe -> recipe.setRecipeSource("x".repeat(256)));
	}

	@ParameterizedTest
	@MethodSource("invalidIngredientValues")
	void shouldRejectInvalidIngredient(Consumer<RecipeIngredient> change) {
		Recipe recipe = newRecipe();
		RecipeIngredient ingredient = newIngredient(UUID.randomUUID(), 0, "50");
		recipe.addIngredient(ingredient);
		change.accept(ingredient);

		assertThatThrownBy(() -> em.persistAndFlush(recipe)).isInstanceOf(ConstraintViolationException.class);
	}

	static Stream<Consumer<RecipeIngredient>> invalidIngredientValues() {
		return Stream.of(
				ingredient -> ingredient.setFoodOid(null),
				ingredient -> ingredient.setPosition(null),
				ingredient -> ingredient.setPosition(-1),
				ingredient -> ingredient.setPreparationState(null),
				ingredient -> ingredient.setPreparationState("Raw"),
				ingredient -> ingredient.setPreparationState("R".repeat(51)),
				ingredient -> ingredient.setUnit(null),
				ingredient -> ingredient.setUnit("water glass"),
				ingredient -> ingredient.setUnit("U".repeat(51)),
				ingredient -> ingredient.setAmount(null),
				ingredient -> ingredient.setAmount(new BigDecimal("0.004")));
	}

	@Test
	void shouldNotPrintRelationsInToString() {
		Recipe recipe = newRecipe();
		RecipeIngredient ingredient = newIngredient(UUID.randomUUID(), 0, "50");
		recipe.addIngredient(ingredient);

		assertThat(recipe.toString()).doesNotContain("ingredients");
		assertThat(ingredient.toString()).doesNotContain("recipe=");
	}

	private static Recipe newRecipe() {
		return Recipe.builder().name("Lentil soup").description("d".repeat(200)).instructions("Cook it").servings(4)
				.yieldAmount(new BigDecimal("1200.50")).yieldUnit("GRAM").recipeSource("Grandmother").build();
	}

	private static RecipeIngredient newIngredient(UUID foodOid, int position, String amount) {
		return RecipeIngredient.builder().foodOid(foodOid).position(position).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal(amount)).build();
	}
}
