/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.nutrition.TestFoods;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.api.service.RecipeService;

/**
 * The calories of the client replace a failed calculation: the exception that the diary catches must not mark the
 * transaction for rollback (GitHub issue #43). Not transactional, so that the commit is real; removes its own data.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class MealClientCaloriesTest {

	@Autowired
	private UserService userService;

	@Autowired
	private MealService mealService;

	@Autowired
	private FoodService foodService;

	@Autowired
	private RecipeService recipeService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UUID userOid;
	private UUID foodOid;
	private UUID recipeOid;

	@BeforeEach
	void setUp() {
		UserDTO user = new UserDTO();
		user.setFirstName("Ada");
		user.setLastName("Calories");
		user.setEmail("ada.calories@example.com");
		user.setBirthDate(Date.valueOf("1990-01-01"));
		user.setHeight(new BigDecimal("170.0"));
		this.userOid = userService.insert(user).getOid();
		this.foodOid = TestFoods.insertFood(foodService, "80.00");
		this.recipeOid = recipeService.insert(RecipeDTO.builder().name("Client Calories Soup").servings(4)
				.ingredients(List.of(RecipeIngredientDTO.builder().foodOid(foodOid).preparationState("RAW").unit("GRAM")
						.amount(new BigDecimal("100.00")).build())).build()).getOid();
	}

	@AfterEach
	void tearDown() {
		userService.deleteByOid(userOid); // with the meals
		jdbcTemplate.update("DELETE FROM recipe.recipe_ingredients WHERE recipe_oid = ?", recipeOid);
		jdbcTemplate.update("DELETE FROM recipe.recipes WHERE oid = ?", recipeOid);
		TestFoods.deleteFood(jdbcTemplate, foodOid);
	}

	@Test
	void shouldCommitMealWithCaloriesOfClient() {
		MealItemDTO piece = MealItemDTO.builder().foodOid(foodOid).preparationState("RAW").unit("PIECE")
				.amount(BigDecimal.ONE).calories(new BigDecimal("95.00")).build();
		MealItemDTO boiled = MealItemDTO.builder().foodOid(foodOid).preparationState("BOILED").unit("GRAM")
				.amount(BigDecimal.ONE).calories(new BigDecimal("5.00")).build();
		MealItemDTO recipeWithoutYield = MealItemDTO.builder().recipeOid(recipeOid).unit("GRAM").amount(BigDecimal.TEN)
				.calories(new BigDecimal("20.00")).build();

		UUID mealOid = mealService.insert(newMeal(piece, boiled, recipeWithoutYield)).getOid();

		MealDTO found = mealService.findMealByOid(mealOid).orElseThrow();
		assertThat(found.getTotalCalories()).isEqualByComparingTo("120.00");
		assertThat(mealService.update(mealOid, found)).isPresent();
	}

	@Test
	void shouldSaveNothingWhenCaloriesAreNeitherCalculableNorGiven() {
		MealItemDTO piece = MealItemDTO.builder().foodOid(foodOid).preparationState("RAW").unit("PIECE")
				.amount(BigDecimal.ONE).build();

		assertThatThrownBy(() -> mealService.insert(newMeal(piece))).isInstanceOf(InvalidValueException.class)
				.hasMessageContaining("mealItems[0].calories").hasMessageContaining("Cannot convert PIECE into GRAM");

		assertThat(mealService.retrieveMealsForUser(userOid)).isEmpty();
	}

	private MealDTO newMeal(MealItemDTO... items) {
		return MealDTO.builder().userOid(userOid).mealType("LUNCH").mealDate(Date.valueOf("2026-12-30"))
				.mealTime(Time.valueOf("12:30:00")).mealItems(new ArrayList<>(List.of(items))).build();
	}
}
