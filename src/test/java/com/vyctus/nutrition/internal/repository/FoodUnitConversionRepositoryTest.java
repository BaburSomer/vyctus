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
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.internal.entity.FoodUnitConversion;
import com.vyctus.nutrition.internal.entity.FoodUnitConversionId;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class FoodUnitConversionRepositoryTest {

	@Autowired
	private FoodUnitConversionRepository repo;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void shouldSaveAndFindConversionById() {
		UUID foodOid = insertFood("TEST_EGG", "RAW");
		FoodUnitConversionId id = new FoodUnitConversionId(foodOid, "RAW", "PIECE");

		repo.saveAndFlush(newConversion(id, "50.000", "GRAM"));

		assertThat(repo.findById(id)).isPresent();
		assertThat(repo.findById(id).orElseThrow().getAmount()).isEqualByComparingTo("50");
	}

	@Test
	void shouldRetrieveConversionsForFoodOrderedByPreparationStateAndUnit() {
		UUID foodOid = insertFood("TEST_RICE", "RAW", "BOILED");
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(foodOid, "RAW", "WATER_GLASS"), "185.000", "GRAM"));
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(foodOid, "BOILED", "WATER_GLASS"), "160.000", "GRAM"));
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(foodOid, "BOILED", "PORTION"), "200.000", "GRAM"));

		List<FoodUnitConversion> conversions = repo.retrieveConversionsForFood(foodOid);

		assertThat(conversions).extracting(c -> c.getId().getPrepState() + " " + c.getId().getUnit())
				.containsExactly("BOILED PORTION", "BOILED WATER_GLASS", "RAW WATER_GLASS");
	}

	@Test
	void shouldRetrieveConversionsForFoodAndPreparationState() {
		UUID foodOid = insertFood("TEST_RICE", "RAW", "BOILED");
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(foodOid, "RAW", "WATER_GLASS"), "185.000", "GRAM"));
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(foodOid, "BOILED", "WATER_GLASS"), "160.000", "GRAM"));
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(foodOid, "BOILED", "PORTION"), "200.000", "GRAM"));

		List<FoodUnitConversion> conversions = repo.retrieveConversionsForFoodAndPreparationState(foodOid, "BOILED");

		assertThat(conversions).extracting(c -> c.getId().getUnit()).containsExactly("PORTION", "WATER_GLASS");
	}

	@Test
	void shouldIgnoreConversionsOfOtherFoods() {
		UUID eggOid = insertFood("TEST_EGG", "RAW");
		UUID oilOid = insertFood("TEST_OLIVE_OIL", "RAW");
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(eggOid, "RAW", "PIECE"), "50.000", "GRAM"));
		repo.saveAndFlush(newConversion(new FoodUnitConversionId(oilOid, "RAW", "MILLILITER"), "0.910", "GRAM"));

		assertThat(repo.retrieveConversionsForFood(oilOid)).extracting(c -> c.getId().getUnit())
				.containsExactly("MILLILITER");
	}

	@Test
	void shouldRetrieveNoConversionsForFoodWithoutConversions() {
		UUID foodOid = insertFood("TEST_EGG", "RAW");

		assertThat(repo.retrieveConversionsForFood(foodOid)).isEmpty();
		assertThat(repo.retrieveConversionsForFoodAndPreparationState(foodOid, "RAW")).isEmpty();
	}

	@Test
	void shouldDeleteConversion() {
		UUID foodOid = insertFood("TEST_EGG", "RAW");
		FoodUnitConversionId id = new FoodUnitConversionId(foodOid, "RAW", "PIECE");
		repo.saveAndFlush(newConversion(id, "50.000", "GRAM"));

		repo.deleteById(id);
		repo.flush();

		assertThat(repo.findById(id)).isEmpty();
	}

	@Test
	void shouldRejectConversionWithoutNutritionProfile() {
		UUID foodOid = insertFood("TEST_EGG", "RAW");
		FoodUnitConversion conversion = newConversion(new FoodUnitConversionId(foodOid, "BOILED", "PIECE"), "50.000", "GRAM");

		assertThatThrownBy(() -> repo.saveAndFlush(conversion)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRejectConversionWithUnknownUnit() {
		UUID foodOid = insertFood("TEST_EGG", "RAW");
		FoodUnitConversion conversion = newConversion(new FoodUnitConversionId(foodOid, "RAW", "HANDFUL"), "30.000", "GRAM");

		assertThatThrownBy(() -> repo.saveAndFlush(conversion)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRejectConversionWithBaseUnitOtherThanGramOrMilliliter() {
		UUID foodOid = insertFood("TEST_EGG", "RAW");
		FoodUnitConversion conversion = newConversion(new FoodUnitConversionId(foodOid, "RAW", "PIECE"), "0.050", "KILOGRAM");

		assertThatThrownBy(() -> repo.saveAndFlush(conversion)).isInstanceOf(DataIntegrityViolationException.class);
	}

	private FoodUnitConversion newConversion(FoodUnitConversionId id, String amount, String baseUnit) {
		return FoodUnitConversion.builder().id(id).amount(new BigDecimal(amount)).baseUnit(baseUnit).createdBy("test").build();
	}

	private UUID insertFood(String name, String... preparationStates) {
		UUID foodOid = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO nutrition.foods(oid, food_category, name, created_by, version)
				VALUES (?, 'GRAINS_CEREALS', ?, 'test', 0)
				""", foodOid, name);
		for (String preparationState : preparationStates) {
			jdbcTemplate.update("""
					INSERT INTO nutrition.food_nutrition_profiles(food_oid, preparation_state, reference_amount, reference_unit,
					                                              calories, created, created_by, version)
					VALUES (?, ?, 100, 'GRAM', 130, now(), 'test', 0)
					""", foodOid, preparationState);
		}
		return foodOid;
	}

}
