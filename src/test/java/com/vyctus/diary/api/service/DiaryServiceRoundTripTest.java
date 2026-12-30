/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.api.exception.EmptyMealException;
import com.vyctus.diary.api.exception.UnknownMealItemException;
import com.vyctus.diary.api.model.HealthMetricDTO;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.nutrition.TestFoods;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.api.service.RecipeService;

import jakarta.persistence.EntityManager;

/**
 * Inserts and read-change-write round trips through the real services and PostgreSQL (GitHub issues #69 and #70).
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class DiaryServiceRoundTripTest {

	@Autowired
	private UserService userService;

	@Autowired
	private MealService mealService;

	@Autowired
	private HealthMetricService healthMetricService;

	@Autowired
	private FoodService foodService;

	@Autowired
	private RecipeService recipeService;

	@Autowired
	private EntityManager em;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UUID userOid;

	@BeforeEach
	void setUp() {
		UserDTO user = new UserDTO();
		user.setFirstName("Ada");
		user.setLastName("Roundtrip");
		user.setEmail("ada.roundtrip@example.com");
		user.setBirthDate(Date.valueOf(LocalDate.of(1990, 1, 1)));
		user.setHeight(new BigDecimal("170.0"));
		this.userOid = userService.insert(user).getOid();
		flushAndClear();
	}

	@Test
	void shouldInsertMealWithNewOidWhenDtoCarriesUnknownOid() {
		MealDTO dto = newMeal("LUNCH", newItem("80.00"));
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		MealDTO inserted = mealService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(mealService.findMealByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertMealWithNewOidWhenDtoCarriesOidAndVersionOfExistingMeal() {
		MealDTO existing = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO dto = newMeal("DINNER", newItem("150.00"));
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		MealDTO inserted = mealService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(mealService.findMealByOid(existing.getOid())).contains(existing);
		assertThat(mealService.findMealByOid(inserted.getOid()).orElseThrow().getMealType()).isEqualTo("DINNER");
	}

	@Test
	void shouldInsertCopyOfMealWithItemsOfExistingMeal() {
		MealDTO existing = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO copy = newMeal("DINNER", existing.getMealItems().get(0));

		MealDTO inserted = mealService.insert(copy);
		flushAndClear();

		assertThat(mealService.findMealByOid(existing.getOid())).contains(existing);
		MealDTO found = mealService.findMealByOid(inserted.getOid()).orElseThrow();
		assertThat(found.getMealItems()).singleElement().satisfies(item -> {
			assertThat(item.getOid()).isNotEqualTo(existing.getMealItems().get(0).getOid());
			assertThat(item.getCalories()).isEqualByComparingTo("80.00");
		});
	}

	@Test
	void shouldInsertHealthMetricWithNewOidWhenDtoCarriesUnknownOid() {
		HealthMetricDTO dto = newHealthMetric(8, "70.00");
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		HealthMetricDTO inserted = healthMetricService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(healthMetricService.findHealthMetricByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertHealthMetricWithNewOidWhenDtoCarriesOidAndVersionOfExistingHealthMetric() {
		HealthMetricDTO existing = healthMetricService.insert(newHealthMetric(8, "70.00"));
		flushAndClear();
		HealthMetricDTO dto = newHealthMetric(20, "71.00");
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		HealthMetricDTO inserted = healthMetricService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(healthMetricService.findHealthMetricByOid(existing.getOid()).orElseThrow().getWeight())
				.isEqualByComparingTo("70.00");
		assertThat(healthMetricService.findHealthMetricByOid(inserted.getOid()).orElseThrow().getWeight())
				.isEqualByComparingTo("71.00");
	}

	@Test
	void shouldInsertHealthMetricForSeededUser() {
		HealthMetricDTO dto = newHealthMetric(8, "70.00");
		dto.setUserOid(jdbcTemplate.queryForObject(
				"SELECT oid FROM auth.users WHERE created_by = 'ADMIN' ORDER BY height DESC LIMIT 1", UUID.class));

		HealthMetricDTO inserted = healthMetricService.insert(dto);
		flushAndClear();

		// 70 kg and 168 cm
		assertThat(healthMetricService.findHealthMetricByOid(inserted.getOid()).orElseThrow().getBmi())
				.isEqualByComparingTo("24.80");
	}

	@Test
	void shouldUpdateMealReadThroughServiceKeepingItems() {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00"), newItem("150.00")));
		jdbcTemplate.update("UPDATE diary.meal_items SET created_by = 'importer' WHERE meal_oid = ?", meal.getOid());
		meal.setNotes("with tea");

		mealService.update(meal.getOid(), meal);
		flushAndClear();

		MealDTO found = mealService.findMealByOid(meal.getOid()).orElseThrow();
		assertThat(found.getNotes()).isEqualTo("with tea");
		assertThat(found.getTotalCalories()).isEqualByComparingTo("230.00");
		assertThat(found.getMealItems()).extracting(MealItemDTO::getOid)
				.containsExactlyInAnyOrderElementsOf(oidsOf(meal));
		assertThat(jdbcTemplate.queryForList("SELECT created_by FROM diary.meal_items WHERE meal_oid = ?", String.class,
				meal.getOid())).containsExactly("importer", "importer");
	}

	@Test
	void shouldChangeItemAndAddNewItemAndRemoveMissingItem() {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00"), newItem("150.00")));
		MealItemDTO changed = meal.getMealItems().get(0);
		UUID recipeOid = insertRecipe("180.00", "4.00", "CUP");
		changed.setFoodOid(null);
		changed.setPreparationState(null);
		changed.setRecipeOid(recipeOid);
		changed.setUnit("CUP");
		changed.setAmount(new BigDecimal("2.00"));
		changed.setAmountSource("estimate");
		changed.setCalories(new BigDecimal("90.00"));
		meal.setMealItems(new ArrayList<>(List.of(changed, newItem("20.00"))));

		mealService.update(meal.getOid(), meal);
		flushAndClear();

		MealDTO found = mealService.findMealByOid(meal.getOid()).orElseThrow();
		assertThat(found.getTotalCalories()).isEqualByComparingTo("110.00");
		assertThat(found.getMealItems()).hasSize(2);
		assertThat(found.getMealItems()).filteredOn(item -> item.getOid().equals(changed.getOid())).singleElement()
				.satisfies(item -> {
					assertThat(item.getFoodOid()).isNull();
					assertThat(item.getRecipeOid()).isEqualTo(recipeOid);
					assertThat(item.getUnit()).isEqualTo("CUP");
					assertThat(item.getAmount()).isEqualByComparingTo("2.00");
					assertThat(item.getAmountSource()).isEqualTo("estimate");
					assertThat(item.getCalories()).isEqualByComparingTo("90.00");
				});
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogAndIgnoreItemOfAnotherMealWhenAllOwnItemsArePresent(CapturedOutput output) {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO other = insertAndReadBack(newMeal("DINNER", newItem("150.00")));
		UUID foreignOid = other.getMealItems().get(0).getOid();
		List<UUID> ownOids = oidsOf(meal);
		meal.setNotes("with tea");
		meal.getMealItems().add(other.getMealItems().get(0));

		mealService.update(meal.getOid(), meal);
		flushAndClear();

		MealDTO found = mealService.findMealByOid(meal.getOid()).orElseThrow();
		assertThat(found.getNotes()).isEqualTo("with tea");
		assertThat(found.getTotalCalories()).isEqualByComparingTo("80.00");
		assertThat(oidsOf(found)).isEqualTo(ownOids);
		assertThat(mealService.findMealByOid(other.getOid())).contains(other);
		assertThat(output.getOut().lines()).anyMatch(line -> line.contains("WARN") && line.contains(foreignOid.toString())
				&& line.contains(meal.getOid().toString()));
	}

	@Test
	void shouldRejectUpdateWithItemOfAnotherMealWhenOwnItemIsMissing() {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO other = insertAndReadBack(newMeal("DINNER", newItem("150.00")));
		MealDTO input = newMeal("LUNCH", other.getMealItems().get(0));
		input.setVersion(meal.getVersion());
		input.setNotes("with tea");

		assertThatThrownBy(() -> mealService.update(meal.getOid(), input)).isInstanceOf(UnknownMealItemException.class)
				.hasMessageContaining(other.getMealItems().get(0).getOid().toString());
		flushAndClear();

		assertThat(mealService.findMealByOid(meal.getOid())).contains(meal);
		assertThat(mealService.findMealByOid(other.getOid())).contains(other);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogRepeatedItemAsInfoAndKeepFirstUse(CapturedOutput output) {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		UUID itemOid = meal.getMealItems().get(0).getOid();
		MealItemDTO repeated = newItem("150.00");
		repeated.setOid(itemOid);
		meal.getMealItems().add(repeated);

		mealService.update(meal.getOid(), meal);
		flushAndClear();

		MealDTO found = mealService.findMealByOid(meal.getOid()).orElseThrow();
		assertThat(found.getMealItems()).singleElement()
				.satisfies(item -> assertThat(item.getCalories()).isEqualByComparingTo("80.00"));
		assertThat(output.getOut().lines()).anyMatch(line -> line.contains("INFO") && line.contains(itemOid.toString())
				&& line.contains(meal.getOid().toString()));
	}

	@Test
	void shouldNotInsertMealWithoutItems() {
		assertThatThrownBy(() -> mealService.insert(newMeal("LUNCH"))).isInstanceOf(EmptyMealException.class);
		flushAndClear();

		assertThat(mealService.retrieveMealsForUser(userOid)).isEmpty();
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogWarningAndKeepMealWhenUpdateHasNoItems(CapturedOutput output) {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO input = newMeal("DINNER");
		input.setVersion(meal.getVersion());
		input.setNotes("with tea");

		assertThat(mealService.update(meal.getOid(), input)).contains(meal);
		flushAndClear();

		assertThat(mealService.findMealByOid(meal.getOid())).contains(meal);
		assertThat(output.getOut().lines())
				.anyMatch(line -> line.contains("WARN") && line.contains(meal.getOid().toString()));
	}

	@Test
	void shouldReturnStoredVersionAfterMealUpdateAndPatch() {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));

		meal.setNotes("with tea");
		MealDTO updated = mealService.update(meal.getOid(), meal).orElseThrow();
		flushAndClear();
		assertThat(updated.getVersion()).isEqualTo(readVersion(meal)).isGreaterThan(meal.getVersion());

		updated.setNotes("with coffee");
		MealDTO patched = mealService.patchByOid(meal.getOid(), updated).orElseThrow();
		flushAndClear();
		assertThat(patched.getVersion()).isEqualTo(readVersion(meal)).isGreaterThan(updated.getVersion());
	}

	@Test
	void shouldKeepItemAddedByOtherClientWhenUpdateIsOutdated() {
		MealDTO mine = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO theirs = mealService.findMealByOid(mine.getOid()).orElseThrow();
		flushAndClear();
		theirs.getMealItems().add(newItem("150.00"));
		mealService.update(theirs.getOid(), theirs);
		flushAndClear();
		mine.setNotes("with tea");

		assertThatThrownBy(() -> mealService.update(mine.getOid(), mine)).isInstanceOf(StaleVersionException.class);
		flushAndClear();

		MealDTO found = mealService.findMealByOid(mine.getOid()).orElseThrow();
		assertThat(found.getMealItems()).hasSize(2);
		assertThat(found.getNotes()).isNull();
	}

	@Test
	void shouldRaiseMealVersionOnceWhenOnlyItemChanges() {
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		meal.getMealItems().get(0).setAmount(new BigDecimal("120.00"));

		MealDTO updated = mealService.update(meal.getOid(), meal).orElseThrow();
		flushAndClear();

		assertThat(updated.getVersion()).isEqualTo(meal.getVersion() + 1).isEqualTo(readVersion(meal));
	}

	@Test
	void shouldReturnStoredVersionAfterHealthMetricUpdate() {
		HealthMetricDTO metric = healthMetricService.insert(newHealthMetric(8, "70.00"));
		flushAndClear();
		metric.setWeight(new BigDecimal("71.00"));

		HealthMetricDTO updated = healthMetricService.update(metric.getOid(), metric).orElseThrow();
		flushAndClear();

		HealthMetricDTO found = healthMetricService.findHealthMetricByOid(metric.getOid()).orElseThrow();
		assertThat(updated.getVersion()).isEqualTo(found.getVersion()).isGreaterThan(metric.getVersion());
	}

	@Test
	void shouldRejectHealthMetricUpdateFromOutdatedCopy() {
		HealthMetricDTO metric = healthMetricService.insert(newHealthMetric(8, "70.00"));
		flushAndClear();
		metric.setWeight(new BigDecimal("71.00"));
		healthMetricService.update(metric.getOid(), metric);
		flushAndClear();
		metric.setWeight(new BigDecimal("72.00"));

		assertThatThrownBy(() -> healthMetricService.update(metric.getOid(), metric))
				.isInstanceOf(StaleVersionException.class);
		flushAndClear();

		assertThat(healthMetricService.findHealthMetricByOid(metric.getOid()).orElseThrow().getWeight())
				.isEqualByComparingTo("71.00");
	}

	private Integer readVersion(MealDTO meal) {
		Integer version = mealService.findMealByOid(meal.getOid()).orElseThrow().getVersion();
		flushAndClear();
		return version;
	}

	private static List<UUID> oidsOf(MealDTO meal) {
		return meal.getMealItems().stream().map(MealItemDTO::getOid).toList();
	}

	private MealDTO insertAndReadBack(MealDTO meal) {
		MealDTO inserted = mealService.insert(meal);
		flushAndClear();
		MealDTO found = mealService.findMealByOid(inserted.getOid()).orElseThrow();
		flushAndClear();
		return found;
	}

	@Test
	void shouldKeepSmallestAcceptedValuesOfMealItem() {
		MealItemDTO water = newItem("0");
		water.setAmount(new BigDecimal("0.01"));

		MealDTO found = insertAndReadBack(newMeal("SNACK", water));

		assertThat(found.getTotalCalories()).isEqualByComparingTo("0");
		assertThat(found.getMealItems()).singleElement()
				.satisfies(item -> assertThat(item.getAmount()).isEqualByComparingTo("0.01"));
	}

	@Test
	void shouldKeepSmallestAcceptedWeight() {
		HealthMetricDTO inserted = healthMetricService.insert(newHealthMetric(8, "0.01"));
		flushAndClear();

		HealthMetricDTO found = healthMetricService.findHealthMetricByOid(inserted.getOid()).orElseThrow();
		assertThat(found.getWeight()).isEqualByComparingTo("0.01");
		assertThat(found.getBmi()).isEqualByComparingTo("0");
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}

	private MealDTO newMeal(String mealType, MealItemDTO... items) {
		return MealDTO.builder().userOid(userOid).mealType(mealType).mealDate(Date.valueOf(LocalDate.of(2026, 12, 28)))
				.mealTime(Time.valueOf(LocalTime.of(12, 30))).mealItems(new ArrayList<>(List.of(items))).build();
	}

	/** 100 GRAM of a food that has the given calories. */
	private MealItemDTO newItem(String calories) {
		return MealItemDTO.builder().foodOid(TestFoods.insertFood(foodService, calories)).preparationState("RAW")
				.unit("GRAM").amount(new BigDecimal("100.00")).calories(new BigDecimal(calories)).build();
	}

	@Test
	void shouldCalculateCaloriesOfFoodAndRecipe() {
		MealItemDTO food = newItem("80.00");
		food.setAmount(new BigDecimal("0.25"));
		food.setUnit("KILOGRAM");
		food.setCalories(null);
		MealItemDTO portions = MealItemDTO.builder().recipeOid(insertRecipe("180.00", "0.90", "KILOGRAM")).unit("PORTION")
				.amount(new BigDecimal("1.50")).build();
		MealItemDTO grams = portions.toBuilder().unit("GRAM").amount(new BigDecimal("300")).build();

		MealDTO found = insertAndReadBack(newMeal("LUNCH", food, portions, grams));

		assertThat(found.getMealItems()).extracting(MealItemDTO::getUnit, MealItemDTO::getCalories)
				.containsExactlyInAnyOrder(tuple("KILOGRAM", new BigDecimal("200.00")),
						tuple("PORTION", new BigDecimal("67.50")), tuple("GRAM", new BigDecimal("60.00")));
		assertThat(found.getTotalCalories()).isEqualByComparingTo("327.50");
	}

	@Test
	void shouldReturnInsertedMealAsItIsStored() {
		MealItemDTO item = newItem("80.00");
		item.setAmount(new BigDecimal("50.005"));

		MealDTO inserted = mealService.insert(newMeal("LUNCH", item));
		flushAndClear();

		assertThat(mealService.findMealByOid(inserted.getOid())).contains(inserted);
	}

	@Test
	void shouldKeepHistoryWhenFoodIsDisabledAndRecipeIsChangedLater() {
		UUID recipeOid = insertRecipe("180.00", "4.00", "CUP");
		MealDTO meal = insertAndReadBack(newMeal("LUNCH", newItem("80.00"),
				MealItemDTO.builder().recipeOid(recipeOid).unit("PORTION").amount(new BigDecimal("1.00")).build()));
		foodService.disableByOid(meal.getMealItems().stream().map(MealItemDTO::getFoodOid).filter(Objects::nonNull)
				.findFirst().orElseThrow());
		RecipeDTO recipe = recipeService.findRecipeByOid(recipeOid).orElseThrow();
		recipe.setServings(2);
		recipe.setEnabled(false);
		recipeService.update(recipeOid, recipe);
		flushAndClear();
		meal.setNotes("with tea");

		MealDTO updated = mealService.update(meal.getOid(), meal).orElseThrow();
		flushAndClear();
		assertThat(updated.getNotes()).isEqualTo("with tea");
		assertThat(updated.getTotalCalories()).isEqualByComparingTo("125.00");

		updated.getMealItems().stream().filter(item -> item.getRecipeOid() != null)
				.forEach(item -> item.setAmount(new BigDecimal("2.00")));
		mealService.update(meal.getOid(), updated);
		flushAndClear();
		assertThat(mealService.findMealByOid(meal.getOid()).orElseThrow().getTotalCalories())
				.isEqualByComparingTo("260.00");
	}

	/** Four portions; the whole recipe has the given calories. */
	private UUID insertRecipe(String calories, String yieldAmount, String yieldUnit) {
		RecipeIngredientDTO ingredient = RecipeIngredientDTO.builder().foodOid(TestFoods.insertFood(foodService, calories))
				.preparationState("RAW").unit("GRAM").amount(new BigDecimal("100.00")).build();
		return recipeService.insert(RecipeDTO.builder().name("Diary Round Trip Soup").servings(4)
				.yieldAmount(new BigDecimal(yieldAmount)).yieldUnit(yieldUnit)
				.ingredients(new ArrayList<>(List.of(ingredient))).build()).getOid();
	}

	private HealthMetricDTO newHealthMetric(int hour, String weight) {
		return HealthMetricDTO.builder().userOid(userOid).weight(new BigDecimal(weight))
				.measurementTime(Timestamp.valueOf(LocalDateTime.of(2026, 12, 28, hour, 0))).build();
	}
}
