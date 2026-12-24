/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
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
class NutritionEntityPersistenceTest {

	@Autowired
	private TestEntityManager em;

	@Test
	void shouldFindSeededUnitType() {
		UnitType mass = em.find(UnitType.class, "MASS");

		assertThat(mass.getDescription()).isEqualTo("DESCR_MASS");
		assertThat(mass.isEnabled()).isTrue();
	}

	@Test
	void shouldFindSeededUnitWithUnitTypeAndBaseFactor() {
		Unit kilogram = em.find(Unit.class, "KILOGRAM");

		assertThat(kilogram.getDescription()).isEqualTo("DESCR_KILOGRAM");
		assertThat(kilogram.getUnitType()).isEqualTo("MASS");
		assertThat(kilogram.getToBaseFactor()).isEqualByComparingTo("1000");
	}

	@Test
	void shouldFindSeededUnitWithoutBaseFactor() {
		Unit piece = em.find(Unit.class, "PIECE");

		assertThat(piece.getUnitType()).isEqualTo("COUNT");
		assertThat(piece.getToBaseFactor()).isNull();
	}

	@Test
	void shouldPersistUnit() {
		em.persistAndFlush(Unit.builder().name("OUNCE").description("DESCR_OUNCE").unitType("MASS")
				.toBaseFactor(new BigDecimal("28.349523")).enabled(true).build());
		em.clear();

		Unit ounce = em.find(Unit.class, "OUNCE");
		assertThat(ounce.getUnitType()).isEqualTo("MASS");
		assertThat(ounce.getToBaseFactor()).isEqualByComparingTo("28.349523");
	}

	@Test
	void shouldRejectUnitNameNotInUpperSnakeCase() {
		Unit unit = Unit.builder().name("ounce").description("DESCR_OUNCE").unitType("MASS").enabled(true).build();

		assertThatThrownBy(() -> em.persistAndFlush(unit)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectUnitDescriptionNotInUpperSnakeCase() {
		Unit unit = Unit.builder().name("OUNCE").description("Ounce").unitType("MASS").enabled(true).build();

		assertThatThrownBy(() -> em.persistAndFlush(unit)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectUnitNameLongerThan50Characters() {
		Unit unit = Unit.builder().name("U".repeat(51)).description("DESCR_U").unitType("MASS").enabled(true).build();

		assertThatThrownBy(() -> em.persistAndFlush(unit)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectUnitWithoutUnitType() {
		Unit unit = Unit.builder().name("OUNCE").description("DESCR_OUNCE").enabled(true).build();

		assertThatThrownBy(() -> em.persistAndFlush(unit)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectUnitWithNonPositiveBaseFactor() {
		Unit unit = Unit.builder().name("OUNCE").description("DESCR_OUNCE").unitType("MASS")
				.toBaseFactor(BigDecimal.ZERO).enabled(true).build();

		assertThatThrownBy(() -> em.persistAndFlush(unit)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectUnitTypeNameNotInUpperSnakeCase() {
		UnitType unitType = UnitType.builder().name("Energy").description("DESCR_ENERGY").enabled(true).build();

		assertThatThrownBy(() -> em.persistAndFlush(unitType)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldPersistFoodUnitConversion() {
		UUID foodOid = insertFoodWithRawProfile();
		FoodUnitConversionId id = new FoodUnitConversionId(foodOid, "RAW", "PIECE");

		em.persistAndFlush(newConversion(id, "50.000"));
		em.clear();

		FoodUnitConversion found = em.find(FoodUnitConversion.class, id);
		assertThat(found.getAmount()).isEqualByComparingTo("50");
		assertThat(found.getBaseUnit()).isEqualTo("GRAM");
		assertThat(found.getCreated()).isNotNull();
		assertThat(found.getVersion()).isZero();
	}

	@Test
	void shouldUpdateFoodUnitConversionAndIncrementVersion() {
		UUID foodOid = insertFoodWithRawProfile();
		FoodUnitConversionId id = new FoodUnitConversionId(foodOid, "RAW", "PIECE");
		FoodUnitConversion conversion = em.persistFlushFind(newConversion(id, "50.000"));

		conversion.setAmount(new BigDecimal("55.000"));
		conversion.setUpdatedBy("test");
		em.flush();
		em.clear();

		FoodUnitConversion found = em.find(FoodUnitConversion.class, id);
		assertThat(found.getAmount()).isEqualByComparingTo("55");
		assertThat(found.getVersion()).isEqualTo(1);
		assertThat(found.getUpdated()).isNotNull();
	}

	@Test
	void shouldRejectFoodUnitConversionWithNonPositiveAmount() {
		UUID foodOid = insertFoodWithRawProfile();
		FoodUnitConversion conversion = newConversion(new FoodUnitConversionId(foodOid, "RAW", "PIECE"), "0");

		assertThatThrownBy(() -> em.persistAndFlush(conversion)).isInstanceOf(ConstraintViolationException.class);
	}

	/*
	 * Out of test scope since GitHub issue #54 (docs/plans/54-audit-fields.md, decision A2):
	 * AuditFieldsListener fills an empty createdBy with the current auditor ("system") before validation,
	 * so a conversion without createdBy is no longer rejected. Covered by AuditFieldsListenerTest and
	 * AuditFieldsServiceIntegrationTest. Re-enable or remove when A2 changes (e.g. with authentication).
	 */
	@Disabled("Obsolete since #54: AuditFieldsListener fills an empty createdBy (decision A2)")
	@Test
	void shouldRejectFoodUnitConversionWithoutCreatedBy() {
		UUID foodOid = insertFoodWithRawProfile();
		FoodUnitConversion conversion = newConversion(new FoodUnitConversionId(foodOid, "RAW", "PIECE"), "50.000");
		conversion.setCreatedBy(null);

		assertThatThrownBy(() -> em.persistAndFlush(conversion)).isInstanceOf(ConstraintViolationException.class);
	}

	private FoodUnitConversion newConversion(FoodUnitConversionId id, String amount) {
		return FoodUnitConversion.builder().id(id).amount(new BigDecimal(amount)).baseUnit("GRAM").createdBy("test").build();
	}

	private UUID insertFoodWithRawProfile() {
		UUID foodOid = UUID.randomUUID();
		em.getEntityManager().createNativeQuery("""
				INSERT INTO nutrition.foods(oid, food_category, name, created_by, version)
				VALUES (?1, 'EGGS', 'TEST_EGG', 'test', 0)
				""").setParameter(1, foodOid).executeUpdate();
		em.getEntityManager().createNativeQuery("""
				INSERT INTO nutrition.food_nutrition_profiles(food_oid, preparation_state, reference_amount, reference_unit,
				                                              calories, created, created_by, version)
				VALUES (?1, 'RAW', 100, 'GRAM', 143, now(), 'test', 0)
				""").setParameter(1, foodOid).executeUpdate();
		return foodOid;
	}

}
