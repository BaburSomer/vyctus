/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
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

/**
 * A conflict on a food has to be found on the food itself, before its profiles are written: otherwise the caller gets a
 * constraint violation instead of an OptimisticLockingFailureException (GitHub issue #70). Not transactional; removes
 * its own data.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class FoodConcurrentUpdateTest {

	@Autowired
	private FoodService foodService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private UUID foodOid;

	@BeforeEach
	void setUp() {
		this.foodOid = foodService.insert(FoodDTO.builder().foodCategory("GRAINS_CEREALS").name("Concurrent rice")
				.nutritionProfiles(new ArrayList<>(List.of(profile("RAW", "360.00")))).build()).getOid();
	}

	@AfterEach
	void tearDown() {
		jdbcTemplate.update("DELETE FROM nutrition.food_nutrition_profiles WHERE food_oid = ?", foodOid);
		jdbcTemplate.update("DELETE FROM nutrition.foods WHERE oid = ?", foodOid);
	}

	@Test
	void shouldRejectSecondOfTwoSimultaneousUpdatesThatAddTheSameProfile() {
		TransactionTemplate second = new TransactionTemplate(transactionManager);
		TransactionTemplate first = new TransactionTemplate(transactionManager);
		first.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

		second.executeWithoutResult(status -> {
			FoodDTO mine = foodService.findFoodByOid(foodOid).orElseThrow();
			first.executeWithoutResult(other -> {
				FoodDTO theirs = foodService.findFoodByOid(foodOid).orElseThrow();
				theirs.getNutritionProfiles().add(profile("BOILED", "130.00"));
				foodService.update(foodOid, theirs);
			});
			mine.getNutritionProfiles().add(profile("BOILED", "140.00"));

			assertThatThrownBy(() -> foodService.update(foodOid, mine))
					.isInstanceOf(OptimisticLockingFailureException.class);
			status.setRollbackOnly();
		});

		assertThat(foodService.findFoodByOid(foodOid).orElseThrow().getNutritionProfiles())
				.filteredOn(profile -> profile.getPrepState().equals("BOILED")).singleElement()
				.satisfies(profile -> assertThat(profile.getCalories()).isEqualByComparingTo("130.00"));
	}

	private static FoodNutritionProfileDTO profile(String prepState, String calories) {
		return FoodNutritionProfileDTO.builder().prepState(prepState).refAmount(new BigDecimal("100.00")).refUnit("GRAM")
				.calories(new BigDecimal(calories)).build();
	}
}
