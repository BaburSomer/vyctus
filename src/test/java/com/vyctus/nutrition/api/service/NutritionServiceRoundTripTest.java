/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.model.FoodUnitConversionDTO;

import jakarta.persistence.EntityManager;

/**
 * Inserts and read-change-write round trips through the real services and PostgreSQL (GitHub issue #69).
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class NutritionServiceRoundTripTest {

	@Autowired
	private FoodService foodService;

	@Autowired
	private EntityManager em;

	@Test
	void shouldUpdateFoodReadThroughServiceKeepingUnitConversions() {
		FoodDTO food = insertRiceAndReadBack();
		food.setDescription("White rice");
		food.getNutritionProfiles().get(0).getUnitConversions().get(0).setAmount(new BigDecimal("190.000"));

		foodService.update(food.getOid(), food);
		flushAndClear();

		FoodDTO found = foodService.findFoodByOid(food.getOid()).orElseThrow();
		assertThat(found.getDescription()).isEqualTo("White rice");
		assertThat(found.getNutritionProfiles()).hasSize(1);
		assertThat(found.getNutritionProfiles().get(0).getUnitConversions()).singleElement().satisfies(conversion -> {
			assertThat(conversion.getUnit()).isEqualTo("CUP");
			assertThat(conversion.getAmount()).isEqualByComparingTo("190");
		});
	}

	@Test
	void shouldInsertFoodWithNewOidWhenDtoCarriesUnknownOid() {
		FoodDTO dto = rice();
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		FoodDTO inserted = foodService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(foodService.findFoodByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertFoodWithNewOidWhenDtoCarriesOidAndVersionOfExistingFood() {
		FoodDTO existing = insertRiceAndReadBack();
		FoodDTO dto = rice();
		dto.setName("Second rice");
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		FoodDTO inserted = foodService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(foodService.findFoodByOid(existing.getOid())).contains(existing);
		assertThat(foodService.findFoodByOid(inserted.getOid()).orElseThrow().getName()).isEqualTo("Second rice");
	}

	@Test
	void shouldInsertCopyOfFoodWithProfilesAndConversionsOfExistingFood() {
		FoodDTO existing = insertRiceAndReadBack();
		FoodDTO copy = foodService.findFoodByOid(existing.getOid()).orElseThrow();
		flushAndClear();
		copy.setOid(null);
		copy.setVersion(null);
		copy.setName("Copied rice");

		FoodDTO inserted = foodService.insert(copy);
		flushAndClear();

		assertThat(foodService.findFoodByOid(existing.getOid())).contains(existing);
		FoodDTO found = foodService.findFoodByOid(inserted.getOid()).orElseThrow();
		assertThat(found.getNutritionProfiles()).singleElement().satisfies(profile -> {
			assertThat(profile.getFoodOid()).isEqualTo(inserted.getOid());
			assertThat(profile.getUnitConversions()).singleElement()
					.satisfies(conversion -> assertThat(conversion.getFoodOid()).isEqualTo(inserted.getOid()));
		});
	}

	private FoodDTO insertRiceAndReadBack() {
		FoodDTO inserted = foodService.insert(rice());
		flushAndClear();
		FoodDTO found = foodService.findFoodByOid(inserted.getOid()).orElseThrow();
		flushAndClear();
		return found;
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}

	private static FoodDTO rice() {
		FoodUnitConversionDTO cup = FoodUnitConversionDTO.builder().unit("CUP").amount(new BigDecimal("185.000"))
				.baseUnit("GRAM").build();
		FoodNutritionProfileDTO raw = FoodNutritionProfileDTO.builder().prepState("RAW").refAmount(new BigDecimal("100.00"))
				.refUnit("GRAM").calories(new BigDecimal("360.00")).unitConversions(new ArrayList<>(List.of(cup))).build();
		return FoodDTO.builder().foodCategory("GRAINS_CEREALS").name("Round trip rice").description("Rice")
				.nutritionProfiles(new ArrayList<>(List.of(raw))).build();
	}
}
