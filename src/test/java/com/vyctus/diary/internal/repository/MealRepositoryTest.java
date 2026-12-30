/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.internal.entity.Meal;
import com.vyctus.diary.internal.entity.MealItem;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class MealRepositoryTest {

	private static final Date DAY_1     = Date.valueOf(LocalDate.of(2026, 12, 20));
	private static final Date DAY_2     = Date.valueOf(LocalDate.of(2026, 12, 21));
	private static final Time MORNING   = Time.valueOf(LocalTime.of(8, 0));
	private static final Time NOON      = Time.valueOf(LocalTime.of(12, 30));
	private static final Time EVENING   = Time.valueOf(LocalTime.of(19, 0));

	@Autowired
	private MealRepository repo;

	@Autowired
	private TestEntityManager em;

	private UUID user1;
	private UUID user2;

	@BeforeEach
	void setUp() {
		this.user1 = UUID.randomUUID();
		this.user2 = UUID.randomUUID();
	}

	@Test
	void shouldSaveMealWithItemsByCascade() {
		Meal meal = newMeal(user1, "BREAKFAST", DAY_1, MORNING);
		meal.addMealItem(newFoodItem("GRAM", "50.00", "80.00"));
		meal.addMealItem(newFoodItem("PIECE", "2.00", "150.00"));

		UUID oid = repo.saveAndFlush(meal).getOid();
		em.clear();

		Meal found = repo.findById(oid).orElseThrow();
		assertThat(found.getMealItems()).hasSize(2);
		assertThat(found.getMealItems()).extracting(MealItem::getMealOid).containsOnly(oid);
	}

	@Test
	void shouldRemoveOrphanMealItem() {
		Meal meal = newMeal(user1, "BREAKFAST", DAY_1, MORNING);
		MealItem item1 = newFoodItem("GRAM", "50.00", "80.00");
		meal.addMealItem(item1);
		meal.addMealItem(newFoodItem("PIECE", "2.00", "150.00"));
		repo.saveAndFlush(meal);
		UUID removedOid = item1.getOid();

		meal.removeMealItem(item1);
		repo.saveAndFlush(meal);
		em.clear();

		assertThat(repo.findById(meal.getOid()).orElseThrow().getMealItems()).hasSize(1);
		assertThat(em.find(MealItem.class, removedOid)).isNull();
	}

	@Test
	void shouldDeleteMealWithItems() {
		Meal meal = newMeal(user1, "DINNER", DAY_1, EVENING);
		MealItem item = newFoodItem("GRAM", "200.00", "300.00");
		meal.addMealItem(item);
		repo.saveAndFlush(meal);

		repo.delete(meal);
		repo.flush();
		em.clear();

		assertThat(repo.findById(meal.getOid())).isEmpty();
		assertThat(em.find(MealItem.class, item.getOid())).isNull();
	}

	@Test
	void shouldRetrieveMealsForUserOrderedByDateAndTime() {
		repo.saveAndFlush(newMeal(user1, "DINNER", DAY_2, EVENING));
		repo.saveAndFlush(newMeal(user1, "BREAKFAST", DAY_2, MORNING));
		repo.saveAndFlush(newMeal(user1, "LUNCH", DAY_1, NOON));
		repo.saveAndFlush(newMeal(user2, "LUNCH", DAY_1, NOON));

		List<Meal> meals = repo.retrieveMealsForUser(user1);

		assertThat(meals).extracting(Meal::getMealType).containsExactly("LUNCH", "BREAKFAST", "DINNER");
		assertThat(meals).extracting(Meal::getUserOid).containsOnly(user1);
	}

	@Test
	void shouldRetrieveMealsForUserAndDateOrderedByTime() {
		repo.saveAndFlush(newMeal(user1, "DINNER", DAY_2, EVENING));
		repo.saveAndFlush(newMeal(user1, "BREAKFAST", DAY_2, MORNING));
		repo.saveAndFlush(newMeal(user1, "LUNCH", DAY_1, NOON));
		repo.saveAndFlush(newMeal(user2, "SNACK", DAY_2, NOON));

		List<Meal> meals = repo.retrieveMealsForUserAndDate(user1, DAY_2);

		assertThat(meals).extracting(Meal::getMealType).containsExactly("BREAKFAST", "DINNER");
	}

	@Test
	void shouldReturnEmptyListWhenUserHasNoMeals() {
		repo.saveAndFlush(newMeal(user1, "LUNCH", DAY_1, NOON));

		assertThat(repo.retrieveMealsForUser(user2)).isEmpty();
		assertThat(repo.retrieveMealsForUserAndDate(user1, DAY_2)).isEmpty();
	}

	@Test
	void shouldRejectDuplicateMealForSameUserTypeDateAndTime() {
		repo.saveAndFlush(newMeal(user1, "LUNCH", DAY_1, NOON));

		assertThatThrownBy(() -> repo.saveAndFlush(newMeal(user1, "LUNCH", DAY_1, NOON)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRejectMealWithUnknownMealType() {
		assertThatThrownBy(() -> repo.saveAndFlush(newMeal(user1, "BRUNCH", DAY_1, NOON)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRejectMealItemWithoutFoodAndRecipe() {
		Meal meal = newMeal(user1, "LUNCH", DAY_1, NOON);
		meal.addMealItem(MealItem.builder().unit("GRAM").amount(new BigDecimal("10.00"))
				.calories(new BigDecimal("10.00")).createdBy("The Tester").build());

		assertThatThrownBy(() -> repo.saveAndFlush(meal)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldTellWhetherVersionOfMealIsOutdated() {
		Meal meal = repo.saveAndFlush(newMeal(user1, "LUNCH", DAY_1, NOON));

		assertThat(repo.isOutdated(meal.getOid(), meal.getVersion())).isFalse();
		assertThat(repo.isOutdated(meal.getOid(), meal.getVersion() + 1)).isTrue();
		assertThat(repo.isOutdated(UUID.randomUUID(), meal.getVersion())).isTrue();
	}

	@Test
	void shouldDeleteOnlyMealsOfGivenUserWithItems() {
		Meal deleted = newMeal(user1, "LUNCH", DAY_1, NOON);
		deleted.addMealItem(newFoodItem("GRAM", "100.00", "80.00"));
		repo.saveAndFlush(deleted);
		repo.saveAndFlush(newMeal(user1, "DINNER", DAY_1, EVENING));
		Meal kept = repo.saveAndFlush(newMeal(user2, "LUNCH", DAY_1, NOON));
		em.clear();

		repo.deleteByUserOid(user1);
		em.flush();
		em.clear();

		assertThat(repo.retrieveMealsForUser(user1)).isEmpty();
		assertThat(em.find(MealItem.class, deleted.getMealItems().iterator().next().getOid())).isNull();
		assertThat(repo.findById(kept.getOid())).isPresent();
	}

	@Test
	void shouldDeleteMealsOfUserWithTwoStatements() {
		for (Time time : new Time[] { MORNING, NOON, EVENING }) {
			Meal meal = newMeal(user1, "LUNCH", DAY_1, time);
			meal.addMealItem(newFoodItem("GRAM", "100.00", "80.00"));
			repo.saveAndFlush(meal);
		}
		em.clear();
		Statistics statistics = em.getEntityManager().getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();

		repo.deleteByUserOid(user1);
		em.flush();

		assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
		statistics.setStatisticsEnabled(false);
		assertThat(repo.retrieveMealsForUser(user1)).isEmpty();
	}

	private Meal newMeal(UUID userOid, String mealType, Date mealDate, Time mealTime) {
		return Meal.builder().userOid(userOid).mealType(mealType).mealDate(mealDate).mealTime(mealTime)
				.totalCalories(new BigDecimal("230.00")).createdBy("The Tester").build();
	}

	private MealItem newFoodItem(String unit, String amount, String calories) {
		return MealItem.builder().foodOid(UUID.randomUUID()).preparationState("RAW").unit(unit).amount(new BigDecimal(amount))
				.calories(new BigDecimal(calories)).createdBy("The Tester").build();
	}

}
