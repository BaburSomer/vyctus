/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.internal.entity.Recipe;

import jakarta.persistence.EntityManager;

/**
 * Two transactions change the same recipe at the same time (GitHub issue #70). Not transactional; removes its own data.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class RecipeConcurrentUpdateTest {

	@Autowired
	private RecipeService recipeService;

	@Autowired
	private FoodService foodService;

	@Autowired
	private EntityManager em;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private UUID foodOid;
	private UUID recipeOid;

	@BeforeEach
	void setUp() {
		this.foodOid = foodService.insert(FoodDTO.builder().foodCategory("GRAINS_CEREALS").name("Concurrent recipe rice")
				.nutritionProfiles(List.of(FoodNutritionProfileDTO.builder().prepState("RAW")
						.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal("360.00")).build()))
				.build()).getOid();
		this.recipeOid = recipeService.insert(RecipeDTO.builder().name("Concurrent pilaf").servings(4)
				.ingredients(List.of(ingredient())).build()).getOid();
	}

	@AfterEach
	void tearDown() {
		jdbcTemplate.update("DELETE FROM recipe.recipe_ingredients WHERE recipe_oid = ?", recipeOid);
		jdbcTemplate.update("DELETE FROM recipe.recipes WHERE oid = ?", recipeOid);
		jdbcTemplate.update("DELETE FROM nutrition.food_nutrition_profiles WHERE food_oid = ?", foodOid);
		jdbcTemplate.update("DELETE FROM nutrition.foods WHERE oid = ?", foodOid);
	}

	@Test
	void shouldRejectUpdateWhenIngredientsAreReplacedAfterRecipeIsLoaded() {
		RecipeDTO mine = recipeService.findRecipeByOid(recipeOid).orElseThrow();

		inSecondTransaction(() -> {
			em.find(Recipe.class, recipeOid); // loads the recipe without its ingredients, as the update does
			inOtherTransaction(this::replaceIngredients);

			assertThatThrownBy(() -> recipeService.update(recipeOid, mine))
					.isInstanceOf(OptimisticLockingFailureException.class);
		});
	}

	@Test
	void shouldRejectUpdateWhenRecipeIsChangedAfterItsIngredientsAreLoaded() {
		inSecondTransaction(() -> {
			RecipeDTO mine = recipeService.findRecipeByOid(recipeOid).orElseThrow();
			inOtherTransaction(this::replaceIngredients);
			mine.setDescription("Mine");

			assertThatThrownBy(() -> recipeService.update(recipeOid, mine))
					.isInstanceOf(OptimisticLockingFailureException.class);
		});

		assertThat(recipeService.findRecipeByOid(recipeOid).orElseThrow().getDescription()).isNull();
	}

	private void replaceIngredients() {
		RecipeDTO theirs = recipeService.findRecipeByOid(recipeOid).orElseThrow();
		theirs.setIngredients(new ArrayList<>(List.of(ingredient())));
		recipeService.update(recipeOid, theirs);
	}

	private void inSecondTransaction(Runnable work) {
		new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
			work.run();
			status.setRollbackOnly();
		});
	}

	private void inOtherTransaction(Runnable work) {
		TransactionTemplate other = new TransactionTemplate(transactionManager);
		other.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		other.executeWithoutResult(status -> work.run());
	}

	private RecipeIngredientDTO ingredient() {
		return RecipeIngredientDTO.builder().foodOid(foodOid).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal("200.00")).build();
	}
}
