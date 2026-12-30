/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

import static com.vyctus.common.logging.LogAssertions.assertLogged;
import static org.mockito.Mockito.doThrow;
import static com.vyctus.common.logging.LogAssertions.assertOnlyLogged;
import static com.vyctus.common.logging.LogAssertions.assertNothingLogged;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.diary.api.exception.EmptyMealException;
import com.vyctus.diary.api.exception.InvalidMealTypeException;
import com.vyctus.diary.api.exception.UnknownMealItemException;
import com.vyctus.diary.api.exception.UnknownUserException;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.diary.api.service.MealTypeService;
import com.vyctus.diary.internal.entity.Meal;
import com.vyctus.diary.internal.entity.MealItem;
import com.vyctus.diary.internal.mapper.MealItemMapper;
import com.vyctus.diary.internal.mapper.MealMapper;
import com.vyctus.diary.internal.repository.MealRepository;
import com.vyctus.nutrition.api.exception.InvalidPreparationStateException;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.exception.MissingNutritionProfileException;
import com.vyctus.nutrition.api.exception.UnconvertibleUnitException;
import com.vyctus.nutrition.api.exception.UnknownFoodException;
import com.vyctus.nutrition.api.model.NutritionValuesDTO;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.nutrition.api.service.NutritionCalculationService;
import com.vyctus.nutrition.api.service.PreparationStateService;
import com.vyctus.nutrition.api.service.UnitService;
import com.vyctus.recipe.api.exception.UnknownRecipeException;
import com.vyctus.recipe.api.service.RecipeService;

@ExtendWith(MockitoExtension.class)
class MealServiceImplTest {

	private static final Date DAY   = Date.valueOf(LocalDate.of(2026, 12, 21));
	private static final Date DAY_2 = Date.valueOf(LocalDate.of(2026, 12, 22));
	private static final Time NOON  = Time.valueOf(LocalTime.of(12, 30));
	private static final Time EVENING = Time.valueOf(LocalTime.of(19, 0));
	private static final Integer VERSION = 3;

	@Mock
	private MealRepository repo;

	@Mock
	private MealMapper mapper;

	@Mock
	private MealItemMapper itemMapper;

	@Mock
	private UserService userService;

	@Mock
	private MealTypeService mealTypeService;

	@Mock
	private FoodService foodService;

	@Mock
	private PreparationStateService preparationStateService;

	@Mock
	private UnitService unitService;

	@Mock
	private RecipeService recipeService;

	@Mock
	private NutritionCalculationService calculationService;

	/** What the calculation returns for a food or recipe; empty where it fails. */
	private final Map<UUID, BigDecimal> calculated = new HashMap<>();

	@InjectMocks
	private MealServiceImpl service;

	private UUID userOid;
	private UserDTO user;

	private Meal meal;
	private MealDTO mealDto;

	@BeforeEach
	void setUp() {
		lenient().when(calculationService.calculateNutrition(any(), any(), any(), any()))
				.thenAnswer(call -> calculatedFor(call.getArgument(0)));
		lenient().when(recipeService.calculateNutrition(any(), any(), any()))
				.thenAnswer(call -> calculatedFor(call.getArgument(0)));

		this.userOid = UUID.randomUUID();
		this.user = new UserDTO();
		this.user.setOid(userOid);

		this.meal = Meal.builder().oid(UUID.randomUUID()).userOid(userOid).mealType("LUNCH").mealDate(DAY).mealTime(NOON)
				.totalCalories(new BigDecimal("80.00")).notes("salad").version(VERSION).createdBy("The Tester").build();
		this.meal.addMealItem(item("80.00"));
		this.mealDto = MealDTO.builder().oid(meal.getOid()).userOid(userOid).mealType("LUNCH").mealDate(DAY).mealTime(NOON)
				.totalCalories(new BigDecimal("80.00")).notes("salad").build();

		lenient().when(foodService.isValidFood(any())).thenReturn(true);
		lenient().when(recipeService.isValidRecipe(any())).thenReturn(true);
		lenient().when(preparationStateService.isValidPreparationState("RAW")).thenReturn(true);
		lenient().when(unitService.isValidUnit("GRAM")).thenReturn(true);
	}

	@Test
	void shouldFindMealByOid() {
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.findMealByOid(meal.getOid())).contains(mealDto);
	}

	@Test
	void shouldReturnEmptyWhenMealDoesNotExist() {
		UUID oid = UUID.randomUUID();
		when(repo.findById(oid)).thenReturn(Optional.empty());

		assertThat(service.findMealByOid(oid)).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldRetrieveMealsForUser() {
		when(repo.retrieveMealsForUser(userOid)).thenReturn(List.of(meal));
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.retrieveMealsForUser(userOid)).containsExactly(mealDto);
	}

	@Test
	void shouldRetrieveMealsForUserAndDate() {
		when(repo.retrieveMealsForUserAndDate(userOid, DAY)).thenReturn(List.of(meal));
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.retrieveMealsForUserAndDate(userOid, DAY)).containsExactly(mealDto);
	}

	@Test
	void shouldReturnEmptyListWhenUserHasNoMealsOnDate() {
		when(repo.retrieveMealsForUserAndDate(userOid, DAY_2)).thenReturn(List.of());

		assertThat(service.retrieveMealsForUserAndDate(userOid, DAY_2)).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldInsertMealWithTotalCaloriesCalculatedFromItems() {
		MealDTO input = MealDTO.builder().userOid(userOid).mealType("BREAKFAST").mealDate(DAY).mealTime(NOON)
				.totalCalories(new BigDecimal("999.00")).mealItems(List.of(itemDto("80.00"), itemDto("150.00"))).build();
		Meal entity = Meal.builder().userOid(userOid).mealType("BREAKFAST").mealDate(DAY).mealTime(NOON)
				.totalCalories(new BigDecimal("999.00")).build();
		entity.addMealItem(item("80.00"));
		entity.addMealItem(item("150.00"));

		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mealTypeService.isValidMealType("BREAKFAST")).thenReturn(true);
		when(mapper.toEntity(input)).thenReturn(entity);
		when(repo.save(entity)).thenReturn(entity);
		when(mapper.toDto(entity)).thenReturn(mealDto);

		MealDTO result = service.insert(input);

		ArgumentCaptor<Meal> saved = ArgumentCaptor.forClass(Meal.class);
		verify(repo).save(saved.capture());
		assertThat(saved.getValue().getTotalCalories()).isEqualByComparingTo("230.00");
		assertThat(result).isEqualTo(mealDto);
	}

	@ParameterizedTest
	@NullAndEmptySource
	void shouldThrowEmptyMealExceptionWhenInsertingMealWithoutItems(List<MealItemDTO> items) {
		MealDTO input = MealDTO.builder().userOid(userOid).mealType("SNACK").mealDate(DAY).mealTime(NOON).mealItems(items)
				.build();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mealTypeService.isValidMealType("SNACK")).thenReturn(true);

		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(EmptyMealException.class);

		verify(repo, never()).save(any());
	}

	@Test
	void shouldThrowUnknownUserExceptionWhenInsertingMealForUnknownUser() {
		MealDTO input = MealDTO.builder().userOid(userOid).mealType("LUNCH").mealDate(DAY).mealTime(NOON).build();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.insert(input))
				.isInstanceOf(UnknownUserException.class)
				.hasMessageContaining(userOid.toString());

		verify(repo, never()).save(any());
	}

	@Test
	void shouldThrowInvalidMealTypeExceptionWhenInsertingMealWithUnknownMealType() {
		MealDTO input = MealDTO.builder().userOid(userOid).mealType("BRUNCH").mealDate(DAY).mealTime(NOON).build();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mealTypeService.isValidMealType("BRUNCH")).thenReturn(false);

		assertThatThrownBy(() -> service.insert(input))
				.isInstanceOf(InvalidMealTypeException.class)
				.hasMessageContaining("BRUNCH");

		verify(repo, never()).save(any());
	}

	@Test
	void shouldUpdateMealAndReplaceItemsAndRecalculateTotalCalories() {
		MealItemDTO newItemDto1 = itemDto("100.00");
		MealItemDTO newItemDto2 = itemDto("250.00");
		MealItem newItem1 = item("100.00");
		MealItem newItem2 = item("250.00");
		MealDTO input = MealDTO.builder().mealType("DINNER").mealDate(DAY_2).mealTime(EVENING).notes("pasta")
				.mealItems(List.of(newItemDto1, newItemDto2)).version(VERSION).build();

		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);
		when(itemMapper.toEntity(newItemDto1)).thenReturn(newItem1);
		when(itemMapper.toEntity(newItemDto2)).thenReturn(newItem2);
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		Optional<MealDTO> result = service.update(meal.getOid(), input);

		assertThat(result).contains(mealDto);
		assertThat(meal.getMealType()).isEqualTo("DINNER");
		assertThat(meal.getMealDate()).isEqualTo(DAY_2);
		assertThat(meal.getMealTime()).isEqualTo(EVENING);
		assertThat(meal.getNotes()).isEqualTo("pasta");
		assertThat(meal.getUserOid()).isEqualTo(userOid);
		assertThat(meal.getMealItems()).containsExactlyInAnyOrder(newItem1, newItem2);
		assertThat(meal.getMealItems()).allSatisfy(item -> assertThat(item.getMeal()).isSameAs(meal));
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("350.00");
	}

	@Test
	void shouldThrowInvalidMealTypeExceptionWhenUpdatingMealWithUnknownMealType() {
		MealDTO input = MealDTO.builder().mealType("BRUNCH").mealDate(DAY).mealTime(NOON).version(VERSION).build();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("BRUNCH")).thenReturn(false);

		assertThatThrownBy(() -> service.update(meal.getOid(), input)).isInstanceOf(InvalidMealTypeException.class);

		verify(repo, never()).save(any());
	}

	@Test
	void shouldReturnEmptyWhenUpdatingNonExistingMeal() {
		UUID oid = UUID.randomUUID();
		when(repo.findById(oid)).thenReturn(Optional.empty());

		assertThat(service.update(oid, mealDto)).isEmpty();
		verify(repo, never()).save(any());
	}

	@Test
	void shouldPatchOnlyGivenFieldsAndKeepItems() {
		MealDTO input = MealDTO.builder().notes("salad with olive oil").version(VERSION).build();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		Optional<MealDTO> result = service.patchByOid(meal.getOid(), input);

		assertThat(result).contains(mealDto);
		assertThat(meal.getNotes()).isEqualTo("salad with olive oil");
		assertThat(meal.getMealType()).isEqualTo("LUNCH");
		assertThat(meal.getMealDate()).isEqualTo(DAY);
		assertThat(meal.getMealTime()).isEqualTo(NOON);
		assertThat(meal.getMealItems()).hasSize(1);
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("80.00");
		verifyNoInteractions(mealTypeService);
	}

	@Test
	void shouldThrowInvalidMealTypeExceptionWhenPatchingMealWithUnknownMealType() {
		MealDTO input = MealDTO.builder().mealType("BRUNCH").version(VERSION).build();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("BRUNCH")).thenReturn(false);

		assertThatThrownBy(() -> service.patchByOid(meal.getOid(), input)).isInstanceOf(InvalidMealTypeException.class);

		verify(repo, never()).save(any());
	}

	@Test
	void shouldDeleteMeal() {
		when(repo.existsById(meal.getOid())).thenReturn(true);

		assertThat(service.deleteByOid(meal.getOid())).isTrue();
		verify(repo).deleteById(meal.getOid());
	}

	@Test
	void shouldReturnFalseWhenDeletingNonExistingMeal() {
		UUID oid = UUID.randomUUID();
		when(repo.existsById(oid)).thenReturn(false);

		assertThat(service.deleteByOid(oid)).isFalse();
		verify(repo, never()).deleteById(any());
	}

	private NutritionValuesDTO calculatedFor(UUID oid) {
		if (!calculated.containsKey(oid)) {
			throw new MissingNutritionProfileException(oid, "RAW");
		}
		return NutritionValuesDTO.builder().calories(calculated.get(oid)).build();
	}

	/** A new food or recipe whose calculated calories are the given ones. */
	private UUID withCalories(String calories) {
		UUID oid = UUID.randomUUID();
		calculated.put(oid, new BigDecimal(calories));
		return oid;
	}

	private MealItem item(String calories) {
		return MealItem.builder().oid(UUID.randomUUID()).foodOid(withCalories(calories)).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal("100.00")).calories(new BigDecimal(calories)).build();
	}

	private MealItemDTO itemDto(String calories) {
		return MealItemDTO.builder().foodOid(withCalories(calories)).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal("100.00")).calories(new BigDecimal(calories)).build();
	}

	@Test
	void shouldPatchAllGivenFields() {
		MealDTO input = MealDTO.builder().mealType("DINNER").mealDate(DAY_2).mealTime(EVENING).notes("soup")
				.version(VERSION).build();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.patchByOid(meal.getOid(), input)).contains(mealDto);

		assertThat(meal.getMealType()).isEqualTo("DINNER");
		assertThat(meal.getMealDate()).isEqualTo(DAY_2);
		assertThat(meal.getMealTime()).isEqualTo(EVENING);
		assertThat(meal.getNotes()).isEqualTo("soup");
	}

	@Test
	void shouldKeepAllFieldsWhenPatchingMealWithEmptyInput() {
		meal.setNotes("pasta");
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.patchByOid(meal.getOid(), MealDTO.builder().version(VERSION).build())).contains(mealDto);

		assertThat(meal.getMealType()).isEqualTo("LUNCH");
		assertThat(meal.getMealDate()).isEqualTo(DAY);
		assertThat(meal.getMealTime()).isEqualTo(NOON);
		assertThat(meal.getNotes()).isEqualTo("pasta");
		verifyNoInteractions(mealTypeService);
	}

	@Test
	void shouldIgnoreUnknownItemOidWhenAllItemsArePresent() {
		MealItem ownItem = meal.getMealItems().iterator().next();
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(itemDto(ownItem.getOid(), "90.00"), itemDto(UUID.randomUUID(), "250.00")));

		assertThat(meal.getMealItems()).containsExactly(ownItem);
		assertThat(ownItem.getCalories()).isEqualByComparingTo("90.00");
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("90.00");
	}

	@Test
	void shouldIgnoreSecondUseOfSameItemOid() {
		MealItem ownItem = meal.getMealItems().iterator().next();
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(itemDto(ownItem.getOid(), "90.00"), itemDto(ownItem.getOid(), "250.00")));

		assertThat(meal.getMealItems()).containsExactly(ownItem);
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("90.00");
	}

	@Test
	void shouldThrowUnknownMealItemExceptionWhenItemOidIsUnknownAndItemIsMissing() {
		UUID unknownOid = UUID.randomUUID();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);

		assertThatThrownBy(() -> service.update(meal.getOid(), updateInput(itemDto(unknownOid, "250.00"))))
				.isInstanceOf(UnknownMealItemException.class)
				.hasMessageContaining(unknownOid.toString());

		assertThat(meal.getMealType()).isEqualTo("LUNCH");
		assertThat(meal.getMealItems()).hasSize(1);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldRemoveMissingItemWhenAnotherItemIsRepeated() {
		MealItem ownItem = meal.getMealItems().iterator().next();
		meal.addMealItem(item("150.00"));
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(itemDto(ownItem.getOid(), "90.00"), itemDto(ownItem.getOid(), "250.00")));

		assertThat(meal.getMealItems()).containsExactly(ownItem);
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("90.00");
	}

	@ParameterizedTest
	@NullAndEmptySource
	void shouldNotUpdateMealWhenInputHasNoItems(List<MealItemDTO> items) {
		MealDTO input = updateInput();
		input.setMealItems(items);
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.update(meal.getOid(), input)).contains(mealDto);

		assertThat(meal.getMealType()).isEqualTo("LUNCH");
		assertThat(meal.getMealItems()).hasSize(1);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldNotUpdateMealWithoutItemsWhenAllItemOidsAreUnknown() {
		meal.getMealItems().clear();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.update(meal.getOid(), updateInput(itemDto(UUID.randomUUID(), "250.00")))).contains(mealDto);

		assertThat(meal.getMealType()).isEqualTo("LUNCH");
		verify(repo, never()).save(any());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectUpdateWhenVersionIsMissingOrNotCurrent(Integer version) {
		MealDTO input = updateInput(itemDto(UUID.randomUUID(), "250.00"));
		input.setVersion(version);
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));

		assertThatThrownBy(() -> service.update(meal.getOid(), input)).isInstanceOf(StaleVersionException.class);

		assertThat(meal.getMealType()).isEqualTo("LUNCH");
		assertThat(meal.getMealItems()).hasSize(1);
		verify(repo, never()).save(any());
		verifyNoInteractions(mealTypeService);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectPatchWhenVersionIsMissingOrNotCurrent(Integer version) {
		MealDTO input = updateInput(itemDto(UUID.randomUUID(), "250.00"));
		input.setVersion(version);
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));

		assertThatThrownBy(() -> service.patchByOid(meal.getOid(), input)).isInstanceOf(StaleVersionException.class);

		assertThat(meal.getMealType()).isEqualTo("LUNCH");
		assertThat(meal.getMealItems()).hasSize(1);
		verify(repo, never()).save(any());
		verifyNoInteractions(mealTypeService);
	}

	private void givenMealIsUpdated() {
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);
	}

	private static MealDTO updateInput(MealItemDTO... items) {
		return MealDTO.builder().mealType("DINNER").mealDate(DAY_2).mealTime(EVENING).mealItems(List.of(items))
				.version(VERSION).build();
	}

	private MealItemDTO itemDto(UUID oid, String calories) {
		MealItemDTO dto = itemDto(calories);
		dto.setOid(oid);
		return dto;
	}

	@ParameterizedTest
	@CsvSource({ ", missing", "0.004, too small", "-1.00, too small", "10000.00, too large" })
	void shouldRejectInsertAndUpdateWithInvalidAmount(BigDecimal amount, String problem) {
		MealItemDTO invalid = itemDto("80.00");
		invalid.setAmount(amount);

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid),
				"Invalid mealItems[1].amount: the value is " + problem + ", it must be between 0.01 and 9999.99");
	}

	@Test
	void shouldRejectInsertAndUpdateWhenCalculatedCaloriesAreTooLarge() {
		MealItemDTO invalid = itemDto("10000.00");
		invalid.setCalories(new BigDecimal("80.00"));

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid),
				"Invalid mealItems[1].calories: the value is too large, it must be between 0 and 9999.99");
	}

	@ParameterizedTest
	@CsvSource({ "-800.00, too small", "10000.00, too large" })
	void shouldRejectInsertAndUpdateWithInvalidCaloriesOfClientWhenTheyAreNeeded(BigDecimal calories, String problem) {
		MealItemDTO invalid = notCalculable(itemDto("80.00"));
		invalid.setCalories(calories);

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid),
				"Invalid mealItems[1].calories: the value is " + problem + ", it must be between 0 and 9999.99");
	}

	@Test
	void shouldRejectInsertAndUpdateWhenCaloriesAreNeitherCalculableNorGiven() {
		MealItemDTO invalid = notCalculable(itemDto("80.00"));
		invalid.setCalories(null);

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid),
				"Invalid mealItems[1].calories: they cannot be calculated (Food " + invalid.getFoodOid()
						+ " has no nutrition profile for preparation state RAW), so the item must have new calories");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "999.00", "-1.00" })
	void shouldInsertCalculatedCaloriesInsteadOfThoseOfClient(BigDecimal sent) {
		MealItemDTO food = itemDto("80.00");
		food.setCalories(sent);
		MealItemDTO recipe = recipeItemDto("150.00");
		recipe.setCalories(sent);

		List<MealItemDTO> inserted = insertAndCaptureItems(food, recipe);

		assertThat(inserted).extracting(MealItemDTO::getCalories).containsExactly(new BigDecimal("80.00"),
				new BigDecimal("150.00"));
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("230.00");
		assertThat(food.getCalories()).isEqualTo(sent);
		verify(calculationService).calculateNutrition(food.getFoodOid(), "RAW", new BigDecimal("100.00"), "GRAM");
		verify(recipeService).calculateNutrition(recipe.getRecipeOid(), new BigDecimal("100.00"), "GRAM");
	}

	@Test
	void shouldInsertCaloriesOfClientWhenTheyCannotBeCalculated() {
		MealItemDTO food = notCalculable(itemDto("80.004"));
		MealItemDTO recipe = recipeItemDto("150.00");
		when(recipeService.calculateNutrition(recipe.getRecipeOid(), recipe.getAmount(), "GRAM"))
				.thenThrow(new UnconvertibleUnitException("GRAM", "PORTION"));

		List<MealItemDTO> inserted = insertAndCaptureItems(food, recipe);

		assertThat(inserted).extracting(MealItemDTO::getCalories).containsExactly(new BigDecimal("80.00"),
				new BigDecimal("150.00"));
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("230.00");
	}

	@Test
	void shouldCalculateWithAmountAsItIsStored() {
		MealItemDTO food = itemDto("80.00");
		food.setAmount(new BigDecimal("100.005"));

		List<MealItemDTO> inserted = insertAndCaptureItems(food);

		assertThat(inserted).singleElement().extracting(MealItemDTO::getAmount).isEqualTo(new BigDecimal("100.01"));
		verify(calculationService).calculateNutrition(food.getFoodOid(), "RAW", new BigDecimal("100.01"), "GRAM");
	}

	@Test
	void shouldUpdateChangedAndNewItemsWithCalculatedCalories() {
		MealItem stored = meal.getMealItems().iterator().next();
		MealItemDTO changed = itemDto(stored.getOid(), "90.00");
		changed.setCalories(new BigDecimal("999.00"));
		changed.setAmount(new BigDecimal("50.005"));
		MealItemDTO added = notCalculable(itemDto("20.00"));
		givenMealIsUpdated();
		when(itemMapper.toEntity(added)).thenReturn(item("20.00"));

		service.update(meal.getOid(), updateInput(changed, added));

		assertThat(stored.getCalories()).isEqualTo("90.00");
		assertThat(stored.getAmount()).isEqualTo("50.01");
		assertThat(stored.getPreparationState()).isEqualTo("RAW");
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("110.00");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "80", "80.004" })
	void shouldKeepStoredCaloriesOfUnchangedItem(BigDecimal sent) {
		MealItem stored = meal.getMealItems().iterator().next();
		calculated.put(stored.getFoodOid(), new BigDecimal("85.00")); // the food was corrected since
		MealItemDTO unchanged = unchangedDto(stored);
		unchanged.setAmount(new BigDecimal("100"));
		unchanged.setCalories(sent);
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(unchanged));

		assertThat(stored.getCalories()).isEqualByComparingTo("80.00");
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("80.00");
	}

	@Test
	void shouldCalculateStoredItemWithNewAmountFromCurrentValues() {
		MealItem stored = meal.getMealItems().iterator().next();
		calculated.put(stored.getFoodOid(), new BigDecimal("170.00"));
		MealItemDTO changed = unchangedDto(stored);
		changed.setAmount(new BigDecimal("200.00"));
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(changed));

		assertThat(stored.getCalories()).isEqualByComparingTo("170.00");
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("170.00");
	}

	@ParameterizedTest
	@CsvSource({ ", 80.00", "80.00, 80.00", "95.00, 95.00" })
	void shouldAcceptCorrectedCaloriesOfUnchangedItemOnlyWhenTheyCannotBeCalculated(BigDecimal sent, BigDecimal expected) {
		MealItem stored = meal.getMealItems().iterator().next();
		calculated.remove(stored.getFoodOid());
		MealItemDTO unchanged = unchangedDto(stored);
		unchanged.setCalories(sent);
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(unchanged));

		assertThat(stored.getCalories()).isEqualByComparingTo(expected);
		assertThat(meal.getTotalCalories()).isEqualByComparingTo(expected);
	}

	/** The client corrects calories that it once gave itself; meanwhile they can be calculated. */
	@Test
	void shouldCalculateUnchangedItemWhenClientSendsOtherCalories() {
		MealItem stored = meal.getMealItems().iterator().next();
		calculated.put(stored.getFoodOid(), new BigDecimal("85.00"));
		MealItemDTO corrected = unchangedDto(stored);
		corrected.setCalories(new BigDecimal("95.00"));
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(corrected));

		assertThat(stored.getCalories()).isEqualByComparingTo("85.00");
	}

	/** A client that reads a meal and changes only the amount sends the old calories back. */
	@ParameterizedTest
	@CsvSource({ "80.00, 240.00", ", 240.00", "250.00, 250.00" })
	void shouldScaleStoredCaloriesWhenOnlyAmountChangesAndTheyCannotBeCalculated(BigDecimal sent, BigDecimal expected) {
		MealItem stored = meal.getMealItems().iterator().next();
		calculated.remove(stored.getFoodOid());
		MealItemDTO changed = unchangedDto(stored);
		changed.setAmount(new BigDecimal("300.00"));
		changed.setCalories(sent);
		givenMealIsUpdated();

		service.update(meal.getOid(), updateInput(changed));

		assertThat(stored.getCalories()).isEqualByComparingTo(expected);
		assertThat(meal.getTotalCalories()).isEqualByComparingTo(expected);
	}

	@Test
	void shouldRejectOldCaloriesWhenFoodChangesAndTheyCannotBeCalculated() {
		MealItem stored = meal.getMealItems().iterator().next();
		MealItemDTO changed = notCalculable(itemDto(stored.getOid(), "80.00"));
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);

		assertThatThrownBy(() -> service.update(meal.getOid(), updateInput(changed)))
				.isInstanceOf(InvalidValueException.class).hasMessage(
						"Invalid mealItems[0].calories: they cannot be calculated (Food " + changed.getFoodOid()
								+ " has no nutrition profile for preparation state RAW), so the item must have new calories");

		assertThat(stored.getCalories()).isEqualByComparingTo("80.00");
	}

	private static MealItemDTO unchangedDto(MealItem stored) {
		return MealItemDTO.builder().oid(stored.getOid()).foodOid(stored.getFoodOid())
				.preparationState(stored.getPreparationState()).unit(stored.getUnit()).amount(stored.getAmount())
				.calories(stored.getCalories()).build();
	}

	private MealItemDTO notCalculable(MealItemDTO item) {
		calculated.remove(item.getFoodOid());
		return item;
	}

	private List<MealItemDTO> insertAndCaptureItems(MealItemDTO... items) {
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(mapper.toEntity(any())).thenReturn(meal);
		when(repo.save(meal)).thenReturn(meal);

		service.insert(MealDTO.builder().userOid(userOid).mealType("LUNCH").mealItems(List.of(items)).build());

		ArgumentCaptor<MealDTO> mapped = ArgumentCaptor.forClass(MealDTO.class);
		verify(mapper).toEntity(mapped.capture());
		return mapped.getValue().getMealItems();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "g", "WATER GLASS", "TOO_LONG_UNIT_KEY_WITH_MORE_THAN_FIFTY_CHARACTERS_IN_TOTAL" })
	void shouldRejectInsertAndUpdateWithInvalidUnitKey(String unit) {
		MealItemDTO invalid = itemDto("80.00");
		invalid.setUnit(unit);

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid),
				"Invalid mealItems[1].unit: it must be a unit key in UPPER_SNAKE_CASE with 1 to 50 characters, e.g. GRAM");
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void shouldRejectInsertAndUpdateWithoutOrWithTwoReferences(boolean both) {
		MealItemDTO invalid = itemDto("80.00");
		if (both) {
			invalid.setRecipeOid(UUID.randomUUID());
		} else {
			invalid.setFoodOid(null);
		}

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid),
				"Invalid mealItems[1]: an item must have either a foodOid or a recipeOid, not both and not none");
	}

	@Test
	void shouldRejectInsertAndUpdateWithUnknownFood() {
		MealItemDTO invalid = itemDto("80.00");
		when(foodService.isValidFood(invalid.getFoodOid())).thenReturn(false);

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid), UnknownFoodException.class,
				"Unknown food: " + invalid.getFoodOid());
	}

	@Test
	void shouldRejectInsertAndUpdateWithUnknownRecipe() {
		MealItemDTO invalid = recipeItemDto("80.00");
		when(recipeService.isValidRecipe(invalid.getRecipeOid())).thenReturn(false);

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid), UnknownRecipeException.class,
				"Unknown recipe: " + invalid.getRecipeOid());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = "MELTED")
	void shouldRejectInsertAndUpdateWithInvalidPreparationState(String preparationState) {
		MealItemDTO invalid = itemDto("80.00");
		invalid.setPreparationState(preparationState);

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid), InvalidPreparationStateException.class,
				"Invalid preparation state: " + preparationState
						+ ", mealItems[1].preparationState must be an existing and enabled preparation state");
	}

	@Test
	void shouldRejectInsertAndUpdateWithPreparationStateOfRecipe() {
		MealItemDTO invalid = recipeItemDto("80.00");
		invalid.setPreparationState("RAW");

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid),
				"Invalid mealItems[1].preparationState: it must be empty for a recipe, only a food has a preparation state");
	}

	@Test
	void shouldRejectInsertAndUpdateWithUnknownUnit() {
		MealItemDTO invalid = itemDto("80.00");
		invalid.setUnit("HANDFUL");

		assertInsertAndUpdateAreRejected(List.of(itemDto("500.00"), invalid), InvalidUnitException.class,
				"Invalid unit: HANDFUL, mealItems[1].unit must be an existing and enabled unit");
	}

	@Test
	void shouldNotCheckUnchangedReferencesOfStoredItemAgain() {
		MealItem stored = meal.getMealItems().iterator().next();
		MealItemDTO own = itemDto(stored.getOid(), "80.00");
		own.setFoodOid(stored.getFoodOid());
		lenient().when(foodService.isValidFood(any())).thenReturn(false);
		lenient().when(preparationStateService.isValidPreparationState(any())).thenReturn(false);
		lenient().when(unitService.isValidUnit(any())).thenReturn(false);
		givenMealIsUpdated();

		assertThat(service.update(meal.getOid(), updateInput(own))).contains(mealDto);
	}

	@ParameterizedTest
	@ValueSource(strings = { "food", "preparationState", "unit" })
	void shouldCheckReferencesOfStoredItemWhenOneOfThemChanges(String changed) {
		MealItem stored = meal.getMealItems().iterator().next();
		MealItemDTO own = itemDto(stored.getOid(), "80.00");
		if (!changed.equals("food")) {
			own.setFoodOid(stored.getFoodOid());
		}
		if (changed.equals("preparationState")) {
			own.setPreparationState("BOILED");
		}
		if (changed.equals("unit")) {
			own.setUnit("CUP");
		}
		when(foodService.isValidFood(own.getFoodOid())).thenReturn(false);
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("DINNER")).thenReturn(true);

		assertThatThrownBy(() -> service.update(meal.getOid(), updateInput(own))).isInstanceOf(UnknownFoodException.class);
	}

	private MealItemDTO recipeItemDto(String calories) {
		return MealItemDTO.builder().recipeOid(withCalories(calories)).unit("GRAM").amount(new BigDecimal("100.00"))
				.calories(new BigDecimal(calories)).build();
	}

	@Test
	void shouldRejectInsertAndUpdateWithMissingItem() {
		assertInsertAndUpdateAreRejected(Arrays.asList(itemDto("500.00"), null),
				"Invalid mealItems[1]: the item is missing, every entry of the list must be an item");
	}

	@Test
	void shouldRejectInsertAndUpdateWhenTotalCaloriesAreTooLarge() {
		assertInsertAndUpdateAreRejected(List.of(itemDto("6000.00"), itemDto("6000.00")),
				"Invalid totalCalories: the value is too large, it must be between 0 and 9999.99");
	}

	@Test
	void shouldNotCheckValuesOfIgnoredItem() {
		MealItem stored = meal.getMealItems().iterator().next();
		MealItemDTO own = itemDto("90.00");
		own.setOid(stored.getOid());
		MealItemDTO unknown = itemDto("-1.00");
		unknown.setOid(UUID.randomUUID());
		MealDTO input = MealDTO.builder().mealType("LUNCH").mealDate(DAY).mealTime(NOON).mealItems(List.of(own, unknown))
				.version(VERSION).build();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		assertThat(service.update(meal.getOid(), input)).contains(mealDto);

		assertThat(meal.getTotalCalories()).isEqualByComparingTo("90.00");
	}

	@Test
	void shouldThrowUnknownUserExceptionWhenInsertingMealWithoutUser() {
		MealDTO input = MealDTO.builder().mealType("LUNCH").mealDate(DAY).mealTime(NOON).build();

		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(UnknownUserException.class);

		verifyNoInteractions(userService, repo);
	}

	private void assertInsertAndUpdateAreRejected(List<MealItemDTO> items, String message) {
		assertInsertAndUpdateAreRejected(items, InvalidValueException.class, message);
	}

	private void assertInsertAndUpdateAreRejected(List<MealItemDTO> items, Class<? extends Exception> exception,
			String message) {
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		MealDTO input = MealDTO.builder().userOid(userOid).mealType("LUNCH").mealDate(DAY_2).mealTime(NOON).mealItems(items)
				.version(VERSION).build();

		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(exception).hasMessage(message);
		assertThatThrownBy(() -> service.update(meal.getOid(), input)).isInstanceOf(exception)
				.hasMessage(message);

		assertThat(meal.getMealDate()).isEqualTo(DAY);
		assertThat(meal.getTotalCalories()).isEqualByComparingTo("80.00");
		assertThat(meal.getMealItems()).hasSize(1);
		verify(repo, never()).save(any());
		verify(repo, never()).flush();
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogInsertedMeal(CapturedOutput output) {
		UUID oid = UUID.randomUUID();
		MealDTO input = MealDTO.builder().userOid(userOid).mealType("LUNCH").mealItems(List.of(itemDto("80.00"))).build();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(mapper.toEntity(input)).thenReturn(meal);
		// Like JPA: a new entity gets its oid when it is saved.
		when(repo.save(meal)).thenAnswer(invocation -> {
			meal.setOid(oid);
			return meal;
		});

		service.insert(input);

		assertOnlyLogged(output, MealServiceImpl.class, LogLevel.INFO, "Meal " + oid + " inserted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogUpdatedMeal(CapturedOutput output) {
		MealDTO input = MealDTO.builder().mealType("LUNCH").mealItems(List.of(itemDto("80.00"))).version(VERSION).build();
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(itemMapper.toEntity(any())).thenReturn(item("80.00"));
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		service.update(meal.getOid(), input);

		assertOnlyLogged(output, MealServiceImpl.class, LogLevel.INFO, "Meal " + meal.getOid() + " updated");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogPatchedMeal(CapturedOutput output) {
		mealDto.setVersion(VERSION);
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		service.patchByOid(meal.getOid(), mealDto);

		assertOnlyLogged(output, MealServiceImpl.class, LogLevel.INFO, "Meal " + meal.getOid() + " patched");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogDeletedMeal(CapturedOutput output) {
		when(repo.existsById(meal.getOid())).thenReturn(true);

		service.deleteByOid(meal.getOid());

		assertOnlyLogged(output, MealServiceImpl.class, LogLevel.INFO, "Meal " + meal.getOid() + " deleted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogOnlyWarningWhenUpdateHasNoItems(CapturedOutput output) {
		mealDto.setVersion(VERSION);
		mealDto.setMealItems(List.of());
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		service.update(meal.getOid(), mealDto);

		assertOnlyLogged(output, MealServiceImpl.class, LogLevel.WARN,
				"Meal " + meal.getOid() + " is not updated: a meal must have at least one item");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogWhenNoMealIsChanged(CapturedOutput output) {
		UUID unknown = UUID.randomUUID();
		when(repo.findById(unknown)).thenReturn(Optional.empty());
		when(repo.existsById(unknown)).thenReturn(false);
		when(userService.findUserByOid(userOid)).thenReturn(Optional.empty());

		service.update(unknown, mealDto);
		service.patchByOid(unknown, mealDto);
		service.deleteByOid(unknown);
		assertThatThrownBy(() -> service.insert(mealDto)).isInstanceOf(UnknownUserException.class);

		assertNothingLogged(output, MealServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogInsertAndDeleteOfMealWhenFlushFails(CapturedOutput output) {
		UUID oid = meal.getOid();
		mealDto.setMealItems(List.of(itemDto("80.00")));
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(mapper.toEntity(mealDto)).thenReturn(meal);
		when(repo.save(meal)).thenReturn(meal);
		when(repo.existsById(oid)).thenReturn(true);
		doThrow(new DataIntegrityViolationException("Test")).when(repo).flush();

		assertThatThrownBy(() -> service.insert(mealDto)).isInstanceOf(DataIntegrityViolationException.class);
		assertThatThrownBy(() -> service.deleteByOid(oid)).isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, MealServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogIgnoredUnknownItemAsWarning(CapturedOutput output) {
		UUID ownOid = meal.getMealItems().iterator().next().getOid();
		MealItemDTO own = itemDto("80.00");
		own.setOid(ownOid);
		MealItemDTO ignored = itemDto("150.00");
		ignored.setOid(UUID.randomUUID());
		mealDto.setVersion(VERSION);
		mealDto.setMealItems(List.of(own, ignored));
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		service.update(meal.getOid(), mealDto);

		assertLogged(output, MealServiceImpl.class, LogLevel.WARN,
				"Ignored unknown items in the update of meal " + meal.getOid() + ": [" + ignored.getOid() + "]");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogIgnoredRepeatedItemAsInfo(CapturedOutput output) {
		UUID ownOid = meal.getMealItems().iterator().next().getOid();
		MealItemDTO own = itemDto("80.00");
		own.setOid(ownOid);
		MealItemDTO ignored = itemDto("150.00");
		ignored.setOid(ownOid);
		mealDto.setVersion(VERSION);
		mealDto.setMealItems(List.of(own, ignored));
		when(repo.findById(meal.getOid())).thenReturn(Optional.of(meal));
		when(mealTypeService.isValidMealType("LUNCH")).thenReturn(true);
		when(repo.save(meal)).thenReturn(meal);
		when(mapper.toDto(meal)).thenReturn(mealDto);

		service.update(meal.getOid(), mealDto);

		assertLogged(output, MealServiceImpl.class, LogLevel.INFO,
				"Ignored repeated items in the update of meal " + meal.getOid() + ": [" + ignored.getOid() + "]");
	}
}
