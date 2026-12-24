/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.internal.entity.Food;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfileId;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class FoodRepositoryTest {

	@Autowired
	private FoodRepository repo;

	@Test
	void shouldSaveFoodWithNutritionProfilesAndFindItById() {
		Food food = newFood("Rice", "GRAINS_CEREALS");
		food.addNutritionProfile(newProfile("RAW", "GRAM"));
		food.addNutritionProfile(newProfile("BOILED", "GRAM"));

		Food saved = repo.saveAndFlush(food);

		Food found = repo.findById(saved.getOid()).orElseThrow();
		assertThat(found.getName()).isEqualTo("Rice");
		assertThat(found.getNutritionProfiles()).hasSize(2);
	}

	@Test
	void shouldRetrieveEnabledFoodsForCategoryOrderedByName() {
		repo.saveAndFlush(newFood("Rice", "GRAINS_CEREALS"));
		repo.saveAndFlush(newFood("Oats", "GRAINS_CEREALS"));
		repo.saveAndFlush(newFood("Barley", "GRAINS_CEREALS"));
		repo.saveAndFlush(newFood("Apple", "FRUITS"));
		Food disabled = newFood("Millet", "GRAINS_CEREALS");
		disabled.setEnabled(false);
		repo.saveAndFlush(disabled);

		List<Food> foods = repo.retrieveFoodsForCategory("GRAINS_CEREALS");

		assertThat(foods).extracting(Food::getName).containsExactly("Barley", "Oats", "Rice");
	}

	@Test
	void shouldRetrieveNoFoodsForCategoryWithoutFoods() {
		assertThat(repo.retrieveFoodsForCategory("HERBS_SPICES")).isEmpty();
	}

	@Test
	void shouldDeleteNutritionProfileWithOrphanRemoval() {
		Food food = newFood("Rice", "GRAINS_CEREALS");
		food.addNutritionProfile(newProfile("RAW", "GRAM"));
		food.addNutritionProfile(newProfile("BOILED", "GRAM"));
		Food saved = repo.saveAndFlush(food);

		saved.removeNutritionProfile(saved.getNutritionProfiles().get(0));
		repo.saveAndFlush(saved);

		assertThat(repo.findById(saved.getOid()).orElseThrow().getNutritionProfiles()).hasSize(1);
	}

	@Test
	void shouldRejectDuplicateFoodName() {
		repo.saveAndFlush(newFood("Rice", "GRAINS_CEREALS"));

		assertThatThrownBy(() -> repo.saveAndFlush(newFood("Rice", "GRAINS_CEREALS")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRejectFoodWithUnknownCategory() {
		assertThatThrownBy(() -> repo.saveAndFlush(newFood("Cake", "SWEETS")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRejectNutritionProfileWithUnknownUnit() {
		Food food = newFood("Rice", "GRAINS_CEREALS");
		food.addNutritionProfile(newProfile("RAW", "HANDFUL"));

		assertThatThrownBy(() -> repo.saveAndFlush(food)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRejectNutritionProfileWithUnknownPreparationState() {
		Food food = newFood("Rice", "GRAINS_CEREALS");
		food.addNutritionProfile(newProfile("STEAMED", "GRAM"));

		assertThatThrownBy(() -> repo.saveAndFlush(food)).isInstanceOf(DataIntegrityViolationException.class);
	}

	private Food newFood(String name, String category) {
		return Food.builder().name(name).foodCategory(category).build();
	}

	private FoodNutritionProfile newProfile(String prepState, String unit) {
		return FoodNutritionProfile.builder().id(new FoodNutritionProfileId(null, prepState))
				.refAmount(new BigDecimal("100.00")).refUnit(unit).calories(new BigDecimal("130.00")).build();
	}

}
