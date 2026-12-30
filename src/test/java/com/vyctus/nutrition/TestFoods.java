/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.service.FoodService;

/**
 * Foods for the integration tests of other modules (GitHub issue #43).
 */
public final class TestFoods {

	private TestFoods() {
	}

	/** Saves a food whose only profile is RAW with the given calories in 100 GRAM. */
	public static UUID insertFood(FoodService foodService, String calories) {
		return foodService.insert(FoodDTO.builder().foodCategory("GRAINS_CEREALS").name("Test food " + calories)
				.nutritionProfiles(List.of(FoodNutritionProfileDTO.builder().prepState("RAW")
						.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal(calories)).build()))
				.build()).getOid();
	}

	/** For tests that are not rolled back; the service only disables foods. */
	public static void deleteFood(JdbcTemplate jdbcTemplate, UUID foodOid) {
		jdbcTemplate.update("DELETE FROM nutrition.food_nutrition_profiles WHERE food_oid = ?", foodOid);
		jdbcTemplate.update("DELETE FROM nutrition.foods WHERE oid = ?", foodOid);
	}
}
