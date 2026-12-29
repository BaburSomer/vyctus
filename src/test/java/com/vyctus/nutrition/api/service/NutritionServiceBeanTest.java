/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.api.exception.InvalidFoodCategoryException;
import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.model.FoodUnitConversionDTO;
import com.vyctus.nutrition.api.service.impl.FoodCategoryServiceImpl;
import com.vyctus.nutrition.api.service.impl.FoodServiceImpl;
import com.vyctus.nutrition.api.service.impl.NutritionCalculationServiceImpl;
import com.vyctus.nutrition.api.service.impl.PreparationStateServiceImpl;
import com.vyctus.nutrition.api.service.impl.UnitServiceImpl;

/**
 * Spring wiring of the nutrition api services, and the food aggregate end to end against PostgreSQL.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class NutritionServiceBeanTest {

	@Autowired
	private ApplicationContext context;

	@Autowired
	private FoodService foodService;

	@Autowired
	private NutritionCalculationService calculationService;

	@Test
	void shouldProvideUnitServiceBean() {
		assertThat(context.getBeanProvider(UnitService.class).getIfAvailable()).isInstanceOf(UnitServiceImpl.class);
	}

	@Test
	void shouldProvideFoodCategoryServiceBean() {
		assertThat(context.getBeanProvider(FoodCategoryService.class).getIfAvailable())
				.isInstanceOf(FoodCategoryServiceImpl.class);
	}

	@Test
	void shouldProvidePreparationStateServiceBean() {
		assertThat(context.getBeanProvider(PreparationStateService.class).getIfAvailable())
				.isInstanceOf(PreparationStateServiceImpl.class);
	}

	@Test
	void shouldProvideFoodServiceBean() {
		assertThat(context.getBeanProvider(FoodService.class).getIfAvailable()).isInstanceOf(FoodServiceImpl.class);
	}

	@Test
	void shouldProvideNutritionCalculationServiceBean() {
		assertThat(context.getBeanProvider(NutritionCalculationService.class).getIfAvailable())
				.isInstanceOf(NutritionCalculationServiceImpl.class);
	}

	@Test
	void shouldInsertFoodAndCalculateNutritionWithFoodSpecificUnit() {
		FoodDTO inserted = foodService.insert(rice(profile("RAW", "360.00", conversion("CUP", "185.000")),
				profile("BOILED", "130.00", conversion("CUP", "160.000"))));

		assertThat(inserted.getOid()).isNotNull();
		assertThat(foodService.findFoodByOid(inserted.getOid()).orElseThrow().getNutritionProfiles())
				.flatExtracting(FoodNutritionProfileDTO::getUnitConversions).hasSize(2);
		assertThat(calculationService.calculateNutrition(inserted.getOid(), "RAW", BigDecimal.ONE, "CUP").getCalories())
				.isEqualTo(new BigDecimal("666.00"));
		assertThat(calculationService.calculateNutrition(inserted.getOid(), "BOILED", new BigDecimal("2"), "CUP")
				.getCalories()).isEqualTo(new BigDecimal("416.00"));
	}

	@Test
	void shouldUpdateFoodReplacingProfilesAndConversions() {
		FoodDTO inserted = foodService.insert(rice(profile("RAW", "360.00", conversion("CUP", "185.000")),
				profile("BOILED", "130.00", conversion("CUP", "160.000"))));

		FoodDTO changed = rice(profile("RAW", "365.00", conversion("CUP", "190.000")),
				profile("FRIED", "250.00", conversion("TABLESPOON", "12.000")));
		changed.setAlternateName("Pirinç");
		changed.setVersion(inserted.getVersion());
		FoodDTO updated = foodService.update(inserted.getOid(), changed).orElseThrow();

		assertThat(updated.getAlternateName()).isEqualTo("Pirinç");
		assertThat(updated.getNutritionProfiles()).extracting(FoodNutritionProfileDTO::getPrepState)
				.containsExactlyInAnyOrder("RAW", "FRIED");
		assertThat(calculationService.calculateNutrition(inserted.getOid(), "RAW", BigDecimal.ONE, "CUP").getCalories())
				.isEqualTo(new BigDecimal("693.50"));
		assertThat(calculationService.convert(inserted.getOid(), "FRIED", new BigDecimal("2"), "TABLESPOON", "GRAM"))
				.isEqualByComparingTo("24");
	}

	@Test
	void shouldDisableFoodWithoutDeletingIt() {
		FoodDTO inserted = foodService.insert(rice(profile("RAW", "360.00")));

		assertThat(foodService.disableByOid(inserted.getOid())).isTrue();

		assertThat(foodService.isValidFood(inserted.getOid())).isFalse();
		assertThat(foodService.findFoodByOid(inserted.getOid())).hasValueSatisfying(f -> assertThat(f.getEnabled()).isFalse());
		assertThat(foodService.retrieveFoodsForCategory("GRAINS_CEREALS")).extracting(FoodDTO::getOid)
				.doesNotContain(inserted.getOid());
	}

	@Test
	void shouldRejectUnknownFoodCategoryAgainstSeedData() {
		FoodDTO food = rice(profile("RAW", "360.00"));
		food.setFoodCategory("SWEETS");

		assertThatThrownBy(() -> foodService.insert(food)).isInstanceOf(InvalidFoodCategoryException.class);
	}

	private static FoodDTO rice(FoodNutritionProfileDTO... profiles) {
		return FoodDTO.builder().foodCategory("GRAINS_CEREALS").name("Rice " + System.nanoTime()).description("Rice")
				.nutritionProfiles(new ArrayList<>(List.of(profiles))).build();
	}

	private static FoodNutritionProfileDTO profile(String prepState, String calories, FoodUnitConversionDTO... conversions) {
		return FoodNutritionProfileDTO.builder().prepState(prepState).refAmount(new BigDecimal("100.00")).refUnit("GRAM")
				.calories(new BigDecimal(calories)).unitConversions(new ArrayList<>(List.of(conversions))).build();
	}

	private static FoodUnitConversionDTO conversion(String unit, String amount) {
		return FoodUnitConversionDTO.builder().unit(unit).amount(new BigDecimal(amount)).baseUnit("GRAM").build();
	}

}
