/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.model.FoodUnitConversionDTO;

import jakarta.persistence.EntityManager;

/**
 * Inserts and read-change-write round trips through the real services and PostgreSQL (GitHub issues #69 and #70).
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

	@Test
	void shouldRejectFoodUpdateFromOutdatedCopy() {
		FoodDTO mine = insertRiceAndReadBack();
		FoodDTO theirs = foodService.findFoodByOid(mine.getOid()).orElseThrow();
		flushAndClear();
		theirs.getNutritionProfiles().get(0).getUnitConversions().get(0).setAmount(new BigDecimal("190.000"));
		foodService.update(theirs.getOid(), theirs);
		flushAndClear();
		mine.setDescription("White rice");

		assertThatThrownBy(() -> foodService.update(mine.getOid(), mine)).isInstanceOf(StaleVersionException.class);
		flushAndClear();

		FoodDTO found = foodService.findFoodByOid(mine.getOid()).orElseThrow();
		assertThat(found.getDescription()).isEqualTo("Rice");
		assertThat(found.getNutritionProfiles().get(0).getUnitConversions().get(0).getAmount())
				.isEqualByComparingTo("190");
	}

	@Test
	void shouldRaiseFoodVersionOnceWhenOnlyConversionChanges() {
		FoodDTO food = insertRiceAndReadBack();
		food.getNutritionProfiles().get(0).getUnitConversions().get(0).setAmount(new BigDecimal("190.000"));

		assertVersionIsRaisedOnce(food);
	}

	@Test
	void shouldRaiseFoodVersionOnceWhenOnlyProfileChanges() {
		FoodDTO food = insertRiceAndReadBack();
		food.getNutritionProfiles().get(0).setCalories(new BigDecimal("365.00"));

		assertVersionIsRaisedOnce(food);
	}

	@Test
	void shouldReturnStoredVersionAfterFoodPatch() {
		FoodDTO food = insertRiceAndReadBack();
		food.setDescription("White rice");

		FoodDTO patched = foodService.patchByOid(food.getOid(), food).orElseThrow();
		flushAndClear();

		assertThat(patched.getVersion()).isEqualTo(food.getVersion() + 1)
				.isEqualTo(foodService.findFoodByOid(food.getOid()).orElseThrow().getVersion());
	}

	@Test
	void shouldKeepSmallestAcceptedValuesOfFood() {
		FoodDTO dto = rice();
		dto.getNutritionProfiles().get(0).setRefAmount(new BigDecimal("0.01"));
		dto.getNutritionProfiles().get(0).setCalories(BigDecimal.ZERO);
		dto.getNutritionProfiles().get(0).getUnitConversions().get(0).setAmount(new BigDecimal("0.001"));

		FoodDTO inserted = foodService.insert(dto);
		flushAndClear();

		FoodNutritionProfileDTO found = foodService.findFoodByOid(inserted.getOid()).orElseThrow().getNutritionProfiles().get(0);
		assertThat(found.getRefAmount()).isEqualByComparingTo("0.01");
		assertThat(found.getCalories()).isEqualByComparingTo("0");
		assertThat(found.getUnitConversions().get(0).getAmount()).isEqualByComparingTo("0.001");
	}

	@Test
	void shouldKeepDisabledFoodDisabledWhenUpdateCarriesNoEnabledState() {
		FoodDTO food = insertRiceAndReadBack();
		assertThat(food.getEnabled()).isTrue();
		foodService.disableByOid(food.getOid());
		flushAndClear();
		FoodDTO disabled = foodService.findFoodByOid(food.getOid()).orElseThrow();
		flushAndClear();
		disabled.setEnabled(null);

		foodService.update(food.getOid(), disabled);
		flushAndClear();

		assertThat(foodService.findFoodByOid(food.getOid()).orElseThrow().getEnabled()).isFalse();
	}

	private void assertVersionIsRaisedOnce(FoodDTO food) {
		FoodDTO updated = foodService.update(food.getOid(), food).orElseThrow();
		flushAndClear();

		assertThat(updated.getVersion()).isEqualTo(food.getVersion() + 1)
				.isEqualTo(foodService.findFoodByOid(food.getOid()).orElseThrow().getVersion());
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
