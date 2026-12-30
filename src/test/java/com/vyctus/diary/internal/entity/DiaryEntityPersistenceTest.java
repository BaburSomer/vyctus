/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;

import jakarta.persistence.Column;
import jakarta.validation.ConstraintViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class DiaryEntityPersistenceTest {

	private static final Date      MEAL_DATE        = Date.valueOf(LocalDate.of(2026, 12, 21));
	private static final Time      MEAL_TIME        = Time.valueOf(LocalTime.of(8, 0));
	private static final Timestamp MEASUREMENT_TIME = Timestamp.valueOf(LocalDateTime.of(2026, 12, 21, 7, 30));

	@Autowired
	private TestEntityManager em;

	@Test
	void shouldPersistMealWithItems() {
		Meal meal = newMeal(UUID.randomUUID(), "BREAKFAST");
		meal.addMealItem(newFoodItem("GRAM", "50.00", "80.00"));
		meal.addMealItem(newFoodItem("PIECE", "2.00", "150.00"));

		UUID oid = em.persistFlushFind(meal).getOid();
		em.clear();

		Meal found = em.find(Meal.class, oid);
		assertThat(found.getMealItems()).hasSize(2);
		assertThat(found.getMealItems()).extracting(MealItem::getMealOid).containsOnly(oid);
		assertThat(found.getTotalCalories()).isEqualByComparingTo("230.00");
		assertThat(found.getMealItems()).extracting(MealItem::getPreparationState).containsOnly("RAW");
	}

	@ParameterizedTest
	@ValueSource(strings = { "raw", "P_________________________________________________X" })
	void shouldRejectInvalidPreparationStateOfMealItem(String preparationState) {
		Meal meal = newMeal(UUID.randomUUID(), "LUNCH");
		MealItem item = newFoodItem("GRAM", "100.00", "80.00");
		item.setPreparationState(preparationState);
		meal.addMealItem(item);

		assertThatThrownBy(() -> em.persistAndFlush(meal)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldUpdateMealType() {
		Meal meal = em.persistFlushFind(newMeal(UUID.randomUUID(), "BREAKFAST"));

		meal.setMealType("LUNCH");
		em.flush();
		em.clear();

		assertThat(em.find(Meal.class, meal.getOid()).getMealType()).isEqualTo("LUNCH");
	}

	@Test
	void shouldNotRecurseInToStringOfMealAndMealItem() {
		Meal meal = newMeal(UUID.randomUUID(), "DINNER");
		MealItem item = newFoodItem("GRAM", "100.00", "120.00");
		meal.addMealItem(item);

		assertThatCode(meal::toString).doesNotThrowAnyException();
		assertThatCode(item::toString).doesNotThrowAnyException();
	}

	@Test
	void shouldPersistHealthMetric() {
		UUID userOid = UUID.randomUUID();
		HealthMetric metric = HealthMetric.builder().userOid(userOid).measurementTime(MEASUREMENT_TIME)
				.weight(new BigDecimal("72.50")).bmi(new BigDecimal("25.30")).createdBy("The Tester").build();

		UUID oid = em.persistFlushFind(metric).getOid();
		em.clear();

		HealthMetric found = em.find(HealthMetric.class, oid);
		assertThat(found.getUserOid()).isEqualTo(userOid);
		assertThat(found.getWeight()).isEqualByComparingTo("72.50");
	}

	@Test
	void shouldNotDeclareMeasurementTimeAsUniqueColumn() throws NoSuchFieldException {
		Column column = HealthMetric.class.getDeclaredField("measurementTime").getAnnotation(Column.class);

		assertThat(column.unique()).isFalse();
	}

	@Test
	void shouldRejectMealTypeKeyLongerThan50Characters() {
		MealType mealType = MealType.builder().name("N".repeat(51)).description("DESCR_N").build();

		assertThatThrownBy(() -> em.persistAndFlush(mealType)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldPersistMealTypeWithUpperSnakeCaseKeys() {
		em.persistAndFlush(MealType.builder().name("SECOND_BREAKFAST").description("DESCR_SECOND_BREAKFAST").build());
		em.clear();

		assertThat(em.find(MealType.class, "SECOND_BREAKFAST").getDescription()).isEqualTo("DESCR_SECOND_BREAKFAST");
	}

	@Test
	void shouldRejectMealTypeNameNotInUpperSnakeCase() {
		MealType mealType = MealType.builder().name("second breakfast").description("DESCR_SECOND_BREAKFAST").build();

		assertThatThrownBy(() -> em.persistAndFlush(mealType)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectMealTypeDescriptionNotInUpperSnakeCase() {
		MealType mealType = MealType.builder().name("SECOND_BREAKFAST").description("Second-Breakfast").build();

		assertThatThrownBy(() -> em.persistAndFlush(mealType)).isInstanceOf(ConstraintViolationException.class);
	}

	@ParameterizedTest
	@CsvSource({ "g, 100.00, 80.00", "GRAM, 0.004, 80.00", "GRAM, -1.00, 80.00", "GRAM, 100.00, -1.00" })
	void shouldRejectInvalidMealItem(String unit, String amount, String calories) {
		Meal meal = newMeal(UUID.randomUUID(), "LUNCH");
		meal.addMealItem(newFoodItem(unit, amount, calories));

		assertThatThrownBy(() -> em.persistAndFlush(meal)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectMealItemUnitLongerThan50Characters() {
		Meal meal = newMeal(UUID.randomUUID(), "LUNCH");
		meal.addMealItem(newFoodItem("U".repeat(51), "100.00", "80.00"));

		assertThatThrownBy(() -> em.persistAndFlush(meal)).isInstanceOf(ConstraintViolationException.class);
	}

	@Test
	void shouldRejectMealWithNegativeTotalCalories() {
		Meal meal = newMeal(UUID.randomUUID(), "LUNCH");
		meal.setTotalCalories(new BigDecimal("-1.00"));

		assertThatThrownBy(() -> em.persistAndFlush(meal)).isInstanceOf(ConstraintViolationException.class);
	}

	@ParameterizedTest
	@CsvSource({ "0.004, 25.30", "-72.50, 25.30", "72.50, -25.30" })
	void shouldRejectInvalidHealthMetric(String weight, String bmi) {
		HealthMetric metric = HealthMetric.builder().userOid(UUID.randomUUID()).measurementTime(MEASUREMENT_TIME)
				.weight(new BigDecimal(weight)).bmi(new BigDecimal(bmi)).createdBy("The Tester").build();

		assertThatThrownBy(() -> em.persistAndFlush(metric)).isInstanceOf(ConstraintViolationException.class);
	}

	private Meal newMeal(UUID userOid, String mealType) {
		return Meal.builder().userOid(userOid).mealType(mealType).mealDate(MEAL_DATE).mealTime(MEAL_TIME)
				.totalCalories(new BigDecimal("230.00")).createdBy("The Tester").build();
	}

	private MealItem newFoodItem(String unit, String amount, String calories) {
		return MealItem.builder().foodOid(UUID.randomUUID()).preparationState("RAW").unit(unit).amount(new BigDecimal(amount))
				.calories(new BigDecimal(calories)).createdBy("The Tester").build();
	}

}
