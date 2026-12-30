/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service.impl;

import static com.vyctus.common.logging.LogAssertions.assertLogged;
import static com.vyctus.common.logging.LogAssertions.assertNothingLogged;
import static com.vyctus.common.logging.LogAssertions.assertOnlyLogged;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.nutrition.api.exception.InvalidPreparationStateException;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.exception.MissingNutritionProfileException;
import com.vyctus.nutrition.api.exception.UnconvertibleUnitException;
import com.vyctus.nutrition.api.exception.UnknownFoodException;
import com.vyctus.nutrition.api.model.NutritionValuesDTO;
import com.vyctus.nutrition.api.model.UnitDTO;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.nutrition.api.service.NutritionCalculationService;
import com.vyctus.nutrition.api.service.PreparationStateService;
import com.vyctus.nutrition.api.service.UnitService;
import com.vyctus.recipe.api.exception.EmptyRecipeException;
import com.vyctus.recipe.api.exception.RecipeNameAlreadyUsedException;
import com.vyctus.recipe.api.exception.UnknownRecipeException;
import com.vyctus.recipe.api.exception.UnknownRecipeIngredientException;
import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.internal.entity.Recipe;
import com.vyctus.recipe.internal.entity.RecipeIngredient;
import com.vyctus.recipe.internal.mapper.RecipeIngredientMapper;
import com.vyctus.recipe.internal.mapper.RecipeMapper;
import com.vyctus.recipe.internal.repository.RecipeRepository;

@ExtendWith({ MockitoExtension.class, OutputCaptureExtension.class })
class RecipeServiceImplTest {

	private static final Integer VERSION = 3;
	private static final UUID    LENTILS = UUID.randomUUID();
	private static final UUID    ONION   = UUID.randomUUID();

	@Mock
	private RecipeRepository repo;

	@Mock
	private RecipeMapper mapper;

	@Mock
	private RecipeIngredientMapper ingredientMapper;

	@Mock
	private FoodService foodService;

	@Mock
	private PreparationStateService preparationStateService;

	@Mock
	private UnitService unitService;

	@Mock
	private NutritionCalculationService calculationService;

	@InjectMocks
	private RecipeServiceImpl service;

	private Recipe    recipe;
	private RecipeDTO recipeDto;

	@BeforeEach
	void setUp() {
		this.recipe = Recipe.builder().oid(UUID.randomUUID()).name("Lentil soup").description("Soup")
				.instructions("Cook it").servings(4).yieldAmount(new BigDecimal("1200.00")).yieldUnit("GRAM")
				.recipeSource("Grandmother").version(VERSION).build();
		this.recipe.addIngredient(ingredient(LENTILS, 0));
		this.recipeDto = RecipeDTO.builder().oid(recipe.getOid()).name("Lentil soup").build();

		lenient().when(foodService.isValidFood(LENTILS)).thenReturn(true);
		lenient().when(foodService.isValidFood(ONION)).thenReturn(true);
		lenient().when(preparationStateService.isValidPreparationState("RAW")).thenReturn(true);
		lenient().when(unitService.isValidUnit("GRAM")).thenReturn(true);
		lenient().when(unitService.isValidUnit("PORTION")).thenReturn(true);
	}

	@Test
	void shouldListRecipes() {
		when(repo.listEnabledRecipes()).thenReturn(List.of(recipe));
		when(mapper.toDto(recipe)).thenReturn(recipeDto);

		assertThat(service.listRecipes()).containsExactly(recipeDto);
	}

	@Test
	void shouldFindRecipeByOid() {
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));
		when(mapper.toDto(recipe)).thenReturn(recipeDto);

		assertThat(service.findRecipeByOid(recipe.getOid())).contains(recipeDto);
	}

	@Test
	void shouldReturnEmptyWhenRecipeDoesNotExist() {
		assertThat(service.findRecipeByOid(UUID.randomUUID())).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldAcceptOnlyExistingAndEnabledRecipeAsValid() {
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));

		assertThat(service.isValidRecipe(recipe.getOid())).isTrue();
		recipe.setEnabled(false);
		assertThat(service.isValidRecipe(recipe.getOid())).isFalse();
		assertThat(service.isValidRecipe(UUID.randomUUID())).isFalse();
		assertThat(service.isValidRecipe(null)).isFalse();
	}

	@Test
	void shouldInsertRecipeAsNewRows(CapturedOutput output) {
		RecipeDTO input = input();
		input.setName("  Lentil   soup ");
		when(mapper.toEntity(input)).thenReturn(recipe);
		when(repo.saveAndFlush(recipe)).thenAnswer(call -> {
			assertThat(recipe.getOid()).isNull();
			assertThat(recipe.getVersion()).isNull();
			assertThat(recipe.getName()).isEqualTo("Lentil Soup");
			assertThat(recipe.getIngredients()).allSatisfy(ingredient -> {
				assertThat(ingredient.getOid()).isNull();
				assertThat(ingredient.getVersion()).isNull();
			});
			recipe.setOid(recipeDto.getOid());
			return recipe;
		});
		when(mapper.toDto(recipe)).thenReturn(recipeDto);

		assertThat(service.insert(input)).isEqualTo(recipeDto);

		verify(calculationService).calculateNutrition(LENTILS, "RAW", new BigDecimal("250.00"), "GRAM");
		assertOnlyLogged(output, RecipeServiceImpl.class, LogLevel.INFO, "Recipe " + recipeDto.getOid() + " inserted");
	}

	@ParameterizedTest
	@MethodSource("typedNames")
	void shouldNormalizeNameWhenInsertingUpdatingAndPatching(String typed, String expected) {
		RecipeDTO input = input(ingredientDto(null, LENTILS));
		input.setName(typed);
		when(mapper.toEntity(input)).thenReturn(recipe);
		when(repo.saveAndFlush(recipe)).thenReturn(recipe);
		service.insert(input);
		assertThat(recipe.getName()).isEqualTo(expected);

		recipe.setOid(UUID.randomUUID());
		recipe.setVersion(VERSION);
		recipe.setName("Old name");
		recipe.getIngredients().get(0).setOid(UUID.randomUUID());
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));
		input.setIngredients(List.of(ingredientDto(recipe.getIngredients().get(0).getOid(), LENTILS)));
		service.update(recipe.getOid(), input);
		assertThat(recipe.getName()).isEqualTo(expected);

		recipe.setName("Old name");
		service.patchByOid(recipe.getOid(), RecipeDTO.builder().name(typed).version(VERSION).build());
		assertThat(recipe.getName()).isEqualTo(expected);
	}

	static Stream<Arguments> typedNames() {
		return Stream.of(
				Arguments.of(" mercimek \t çorbası ", "Mercimek Çorbası"),
				Arguments.of("Mercimek\u00a0çorbası", "Mercimek Çorbası"),
				Arguments.of("irmik helvası", "İrmik Helvası"),
				Arguments.of("ıspanak kavurma", "Ispanak Kavurma"),
				Arguments.of("Ice cream", "Ice Cream"),
				Arguments.of("BBQ sauce", "BBQ Sauce"),
				Arguments.of("i\u0307rmik helvası (i\u0307kramlık)", "İrmik Helvası (İkramlık)"), // lower case of İ in Java
				Arguments.of("MI\u0307SI\u0307R c\u0327i\u0307g\u0306i\u0307", "MİSİR Çiği"),
				Arguments.of("menemen (acılı) 2li", "Menemen (Acılı) 2li"),
				Arguments.of("c\u0327orba", "Çorba"),
				Arguments.of("x " + "y".repeat(98), "X Y" + "y".repeat(97)),
				Arguments.of("x  " + "y".repeat(98), "X Y" + "y".repeat(97)));
	}

	@Test
	void shouldInsertRecipeWithoutYieldAndSource() {
		RecipeDTO input = input();
		input.setYieldAmount(null);
		input.setYieldUnit(null);
		input.setRecipeSource(null);
		when(mapper.toEntity(input)).thenReturn(recipe);
		when(repo.saveAndFlush(recipe)).thenReturn(recipe);
		when(mapper.toDto(recipe)).thenReturn(recipeDto);

		assertThat(service.insert(input)).isEqualTo(recipeDto);
	}

	@Test
	void shouldNotLogInsertWhenDatabaseRejectsRecipe(CapturedOutput output) {
		RecipeDTO input = input();
		when(mapper.toEntity(input)).thenReturn(recipe);
		when(repo.saveAndFlush(recipe)).thenThrow(new DataIntegrityViolationException("duplicate"));

		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, RecipeServiceImpl.class);
	}

	@Test
	void shouldThrowRecipeNameAlreadyUsedExceptionWhenInsertingUsedName() {
		when(repo.retrieveOidForName("Lentil Soup")).thenReturn(Optional.of(UUID.randomUUID()));

		assertThatThrownBy(() -> service.insert(input())).hasMessageNotContaining("Lentil")
				.extracting(e -> ((RecipeNameAlreadyUsedException) e).getName()).isEqualTo("Lentil Soup");
		assertInsertRejected(input(), RecipeNameAlreadyUsedException.class,
				"The name is already used by another recipe");
	}

	@ParameterizedTest
	@NullAndEmptySource
	void shouldThrowEmptyRecipeExceptionWhenInsertingRecipeWithoutIngredients(List<RecipeIngredientDTO> ingredients) {
		RecipeDTO input = input();
		input.setIngredients(ingredients);

		assertInsertRejected(input, EmptyRecipeException.class, "at least one ingredient");
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void shouldRejectInvalidValuesWhenInserting(Consumer<RecipeDTO> change, String message) {
		RecipeDTO input = input();
		change.accept(input);

		assertInsertRejected(input, InvalidValueException.class, message);
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				invalid(dto -> dto.setName(null), "Invalid name: "),
				invalid(dto -> dto.setName("  "), "Invalid name: "),
				invalid(dto -> dto.setName("x".repeat(101)), "Invalid name: "),
				invalid(dto -> dto.setRecipeSource("x".repeat(256)), "Invalid recipeSource: "),
				invalid(dto -> dto.setServings(null), "Invalid servings: the value is missing"),
				invalid(dto -> dto.setServings(0), "Invalid servings: the value is too small"),
				invalid(dto -> dto.setServings(1000), "Invalid servings: the value is too large"),
				invalid(dto -> dto.setYieldAmount(null), "Invalid yieldAmount: the value is missing"),
				invalid(dto -> dto.setYieldAmount(new BigDecimal("0.004")), "Invalid yieldAmount: the value is too small"),
				invalid(dto -> dto.setYieldAmount(new BigDecimal("100000")), "Invalid yieldAmount: the value is too large"),
				invalid(dto -> dto.getIngredients().add(null), "Invalid ingredients[1]: "),
				invalid(dto -> dto.getIngredients().get(0).setAmount(null),
						"Invalid ingredients[0].amount: the value is missing"),
				invalid(dto -> dto.getIngredients().get(0).setAmount(new BigDecimal("0.004")),
						"Invalid ingredients[0].amount: the value is too small"),
				invalid(dto -> dto.getIngredients().get(0).setAmount(new BigDecimal("100000")),
						"Invalid ingredients[0].amount: the value is too large"));
	}

	@Test
	void shouldRejectYieldAmountWithoutUnit() {
		RecipeDTO input = input();
		input.setYieldUnit(null);

		assertInsertRejected(input, InvalidUnitException.class, "yieldUnit");
	}

	@Test
	void shouldRejectUnknownYieldUnit() {
		RecipeDTO input = input();
		input.setYieldUnit("HANDFUL");

		assertInsertRejected(input, InvalidUnitException.class,
				"Invalid unit: HANDFUL, yieldUnit must be an existing and enabled unit");
	}

	@Test
	void shouldRejectPortionAsYieldUnit() {
		RecipeDTO input = input();
		input.setYieldUnit("PORTION");

		assertInsertRejected(input, InvalidUnitException.class, "servings");
	}

	@Test
	void shouldRejectIngredientWithInvalidReference() {
		UUID unknownFood = UUID.randomUUID();
		assertInsertRejected(input(ingredientDto(null, unknownFood)), UnknownFoodException.class, unknownFood.toString());
		assertInsertRejected(input(ingredientDto(null, null)), UnknownFoodException.class, "null");

		RecipeDTO unknownState = input();
		unknownState.getIngredients().get(0).setPreparationState("STEAMED");
		assertInsertRejected(unknownState, InvalidPreparationStateException.class, "STEAMED");

		RecipeDTO unknownUnit = input();
		unknownUnit.getIngredients().get(0).setUnit("HANDFUL");
		assertInsertRejected(unknownUnit, InvalidUnitException.class,
				"Invalid unit: HANDFUL, ingredients[0].unit must be an existing and enabled unit");
	}

	@Test
	void shouldRejectIngredientWhoseCaloriesCannotBeCalculated() {
		when(calculationService.calculateNutrition(LENTILS, "RAW", new BigDecimal("250.00"), "GRAM"))
				.thenThrow(new MissingNutritionProfileException(LENTILS, "RAW"))
				.thenThrow(new UnconvertibleUnitException("GRAM", "PIECE"));

		assertInsertRejected(input(), MissingNutritionProfileException.class, LENTILS.toString());
		assertInsertRejected(input(), UnconvertibleUnitException.class, "PIECE");
	}

	@Test
	void shouldUpdateRecipeAndItsIngredients(CapturedOutput output) {
		RecipeIngredient lentils = recipe.getIngredients().get(0);
		RecipeIngredient removed = ingredient(ONION, 1);
		recipe.addIngredient(removed);
		RecipeIngredientDTO onion = ingredientDto(null, ONION);
		RecipeIngredientDTO changed = ingredientDto(lentils.getOid(), LENTILS);
		changed.setAmount(new BigDecimal("300.00"));
		RecipeIngredient added = ingredient(ONION, 99);
		when(ingredientMapper.toEntity(onion)).thenReturn(added);
		givenRecipeIsUpdated();

		assertThat(service.update(recipe.getOid(), input(onion, changed))).contains(recipeDto);

		assertThat(recipe.getName()).isEqualTo("Lentil Soup");
		assertThat(recipe.getDescription()).isEqualTo("New soup");
		assertThat(recipe.getInstructions()).isEqualTo("Cook it slowly");
		assertThat(recipe.getServings()).isEqualTo(6);
		assertThat(recipe.getYieldAmount()).isEqualByComparingTo("1500");
		assertThat(recipe.getRecipeSource()).isEqualTo("Aunt");
		assertThat(recipe.getUpdated()).isNotNull();
		assertThat(recipe.getIngredients()).containsExactly(added, lentils);
		assertThat(recipe.getIngredients()).extracting(RecipeIngredient::getPosition).containsExactly(0, 1);
		assertThat(removed.getRecipe()).isNull();
		assertThat(added.getOid()).isNull();
		assertThat(added.getVersion()).isNull();
		assertThat(lentils.getAmount()).isEqualByComparingTo("300");
		assertOnlyLogged(output, RecipeServiceImpl.class, LogLevel.INFO, "Recipe " + recipe.getOid() + " updated");
	}

	@Test
	void shouldChangeReferencesOfIngredientInPlace() {
		RecipeIngredient ingredient = recipe.getIngredients().get(0);
		RecipeIngredientDTO changed = ingredientDto(ingredient.getOid(), ONION);
		changed.setPreparationState("BOILED");
		changed.setUnit("PIECE");
		when(preparationStateService.isValidPreparationState("BOILED")).thenReturn(true);
		when(unitService.isValidUnit("PIECE")).thenReturn(true);
		givenRecipeIsUpdated();

		service.update(recipe.getOid(), input(changed));

		assertThat(recipe.getIngredients()).containsExactly(ingredient);
		assertThat(ingredient.getFoodOid()).isEqualTo(ONION);
		assertThat(ingredient.getPreparationState()).isEqualTo("BOILED");
		assertThat(ingredient.getUnit()).isEqualTo("PIECE");
		verify(calculationService).calculateNutrition(ONION, "BOILED", new BigDecimal("250.00"), "PIECE");
	}

	@Test
	void shouldNotCheckUnchangedReferencesAgain() {
		RecipeIngredient ingredient = recipe.getIngredients().get(0);
		givenRecipeIsUpdated();

		service.update(recipe.getOid(), input(ingredientDto(ingredient.getOid(), LENTILS)));

		verifyNoInteractions(foodService, preparationStateService, unitService, calculationService);
	}

	@Test
	void shouldKeepOrChangeEnabledStateWhenUpdating() {
		recipe.setEnabled(false);
		RecipeDTO input = input(ingredientDto(recipe.getIngredients().get(0).getOid(), LENTILS));
		givenRecipeIsUpdated();

		service.update(recipe.getOid(), input);
		assertThat(recipe.isEnabled()).isFalse();

		input.setEnabled(true);
		service.update(recipe.getOid(), input);
		assertThat(recipe.isEnabled()).isTrue();
	}

	@Test
	void shouldRemoveYieldWhenUpdateHasNone() {
		RecipeDTO input = input(ingredientDto(recipe.getIngredients().get(0).getOid(), LENTILS));
		input.setYieldAmount(null);
		input.setYieldUnit(null);
		givenRecipeIsUpdated();

		service.update(recipe.getOid(), input);

		assertThat(recipe.getYieldAmount()).isNull();
		assertThat(recipe.getYieldUnit()).isNull();
	}

	@Test
	void shouldReturnEmptyWhenUpdatingUnknownRecipe(CapturedOutput output) {
		assertThat(service.update(UUID.randomUUID(), input())).isEmpty();
		assertThat(service.patchByOid(UUID.randomUUID(), input())).isEmpty();

		assertNothingLogged(output, RecipeServiceImpl.class);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldThrowStaleVersionExceptionWhenVersionIsNotCurrent(Integer version) {
		RecipeDTO input = input();
		input.setVersion(version);

		assertUpdateRejected(input, StaleVersionException.class, recipe.getOid().toString());
		assertThatThrownBy(() -> service.patchByOid(recipe.getOid(), input)).isInstanceOf(StaleVersionException.class);
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void shouldRejectInvalidValuesWhenUpdating(Consumer<RecipeDTO> change, String message) {
		RecipeDTO input = input();
		change.accept(input);

		assertUpdateRejected(input, InvalidValueException.class, message);
	}

	@Test
	void shouldRejectUpdateWithInvalidReference() {
		UUID unknownFood = UUID.randomUUID();

		assertUpdateRejected(input(ingredientDto(null, unknownFood)), UnknownFoodException.class, unknownFood.toString());
		assertUpdateRejected(input(ingredientDto(recipe.getIngredients().get(0).getOid(), unknownFood)),
				UnknownFoodException.class, unknownFood.toString());
	}

	@Test
	void shouldRejectUpdateWithNameOfAnotherRecipeButAcceptItsOwn() {
		when(repo.retrieveOidForName("Lentil Soup")).thenReturn(Optional.of(UUID.randomUUID()));
		assertUpdateRejected(input(), RecipeNameAlreadyUsedException.class,
				"The name is already used by another recipe");

		when(repo.retrieveOidForName("Lentil Soup")).thenReturn(Optional.of(recipe.getOid()));
		givenRecipeIsUpdated();
		assertThat(service.update(recipe.getOid(),
				input(ingredientDto(recipe.getIngredients().get(0).getOid(), LENTILS)))).contains(recipeDto);
	}

	@ParameterizedTest
	@NullAndEmptySource
	void shouldKeepRecipeWhenUpdateHasNoIngredients(List<RecipeIngredientDTO> ingredients, CapturedOutput output) {
		RecipeDTO input = input();
		input.setIngredients(ingredients);
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));
		when(mapper.toDto(recipe)).thenReturn(recipeDto);

		assertThat(service.update(recipe.getOid(), input)).contains(recipeDto);

		assertThat(recipe.getDescription()).isEqualTo("Soup");
		assertThat(recipe.getIngredients()).hasSize(1);
		verify(repo, never()).saveAndFlush(any());
		assertOnlyLogged(output, RecipeServiceImpl.class, LogLevel.WARN,
				"Recipe " + recipe.getOid() + " is not updated: a recipe must have at least one ingredient");
	}

	@Test
	void shouldIgnoreRepeatedIngredient(CapturedOutput output) {
		UUID oid = recipe.getIngredients().get(0).getOid();
		RecipeIngredientDTO repeated = ingredientDto(oid, LENTILS);
		repeated.setAmount(null);
		givenRecipeIsUpdated();

		service.update(recipe.getOid(), input(ingredientDto(oid, LENTILS), repeated));

		assertThat(recipe.getIngredients()).singleElement()
				.satisfies(ingredient -> assertThat(ingredient.getAmount()).isEqualByComparingTo("250"));
		assertLogged(output, RecipeServiceImpl.class, LogLevel.INFO,
				"Ignored repeated ingredients in the update of recipe " + recipe.getOid() + ": [" + oid + "]");
	}

	@Test
	void shouldIgnoreUnknownIngredientWhenNoOwnOneIsMissing(CapturedOutput output) {
		UUID own = recipe.getIngredients().get(0).getOid();
		UUID unknown = UUID.randomUUID();
		givenRecipeIsUpdated();

		service.update(recipe.getOid(), input(ingredientDto(unknown, ONION), ingredientDto(own, LENTILS)));

		assertThat(recipe.getIngredients()).singleElement().satisfies(ingredient -> {
			assertThat(ingredient.getOid()).isEqualTo(own);
			assertThat(ingredient.getPosition()).isZero();
		});
		assertLogged(output, RecipeServiceImpl.class, LogLevel.WARN,
				"Ignored unknown ingredients in the update of recipe " + recipe.getOid() + ": [" + unknown + "]");
	}

	@Test
	void shouldNotLogIgnoredIngredientsWhenUpdateIsRejected(CapturedOutput output) {
		UUID own = recipe.getIngredients().get(0).getOid();
		RecipeIngredientDTO invalid = ingredientDto(own, LENTILS);
		invalid.setAmount(BigDecimal.ZERO);

		assertUpdateRejected(input(ingredientDto(UUID.randomUUID(), ONION), invalid, ingredientDto(own, LENTILS)),
				InvalidValueException.class, "ingredients[1].amount");

		assertNothingLogged(output, RecipeServiceImpl.class);
	}

	@Test
	void shouldRejectUnknownIngredientWhenOwnOneIsMissing() {
		UUID unknown = UUID.randomUUID();

		assertUpdateRejected(input(ingredientDto(unknown, ONION)), UnknownRecipeIngredientException.class,
				unknown.toString());
	}

	@Test
	void shouldRejectUpdateWhenRecipeChangedAfterItWasLoaded() {
		when(repo.isOutdated(recipe.getOid(), VERSION)).thenReturn(true);

		assertUpdateRejected(input(), OptimisticLockingFailureException.class, recipe.getOid().toString());
	}

	@Test
	void shouldPatchOnlyGivenFields(CapturedOutput output) {
		givenRecipeIsUpdated();

		assertThat(service.patchByOid(recipe.getOid(),
				RecipeDTO.builder().servings(8).ingredients(null).version(VERSION).build())).contains(recipeDto);

		assertThat(recipe.getServings()).isEqualTo(8);
		assertThat(recipe.getName()).isEqualTo("Lentil soup");
		assertThat(recipe.getDescription()).isEqualTo("Soup");
		assertThat(recipe.getInstructions()).isEqualTo("Cook it");
		assertThat(recipe.getYieldAmount()).isEqualByComparingTo("1200");
		assertThat(recipe.getYieldUnit()).isEqualTo("GRAM");
		assertThat(recipe.getRecipeSource()).isEqualTo("Grandmother");
		assertThat(recipe.isEnabled()).isTrue();
		assertThat(recipe.getIngredients()).hasSize(1);
		assertOnlyLogged(output, RecipeServiceImpl.class, LogLevel.INFO, "Recipe " + recipe.getOid() + " patched");
	}

	@Test
	void shouldPatchAllGivenFieldsButNoIngredients() {
		RecipeDTO input = input(ingredientDto(null, ONION));
		input.setName(" Red lentil soup ");
		input.setYieldUnit("LITER");
		input.setEnabled(false);
		when(unitService.isValidUnit("LITER")).thenReturn(true);
		givenRecipeIsUpdated();

		service.patchByOid(recipe.getOid(), input);

		assertThat(recipe.getName()).isEqualTo("Red Lentil Soup");
		assertThat(recipe.getDescription()).isEqualTo("New soup");
		assertThat(recipe.getInstructions()).isEqualTo("Cook it slowly");
		assertThat(recipe.getServings()).isEqualTo(6);
		assertThat(recipe.getYieldAmount()).isEqualByComparingTo("1500");
		assertThat(recipe.getYieldUnit()).isEqualTo("LITER");
		assertThat(recipe.getRecipeSource()).isEqualTo("Aunt");
		assertThat(recipe.isEnabled()).isFalse();
		assertThat(recipe.getIngredients()).extracting(RecipeIngredient::getFoodOid).containsExactly(LENTILS);
	}

	@Test
	void shouldCombinePatchedYieldAmountWithStoredUnit() {
		givenRecipeIsUpdated();

		service.patchByOid(recipe.getOid(),
				RecipeDTO.builder().yieldAmount(new BigDecimal("900.00")).version(VERSION).build());

		assertThat(recipe.getYieldAmount()).isEqualByComparingTo("900");
		assertThat(recipe.getYieldUnit()).isEqualTo("GRAM");
	}

	@Test
	void shouldRejectPatchWithInvalidValue() {
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));
		when(repo.retrieveOidForName("Rice Pilaf")).thenReturn(Optional.of(UUID.randomUUID()));

		assertPatchRejected(RecipeDTO.builder().name(" "), InvalidValueException.class);
		assertPatchRejected(RecipeDTO.builder().name("Rice pilaf"), RecipeNameAlreadyUsedException.class);
		assertPatchRejected(RecipeDTO.builder().servings(0), InvalidValueException.class);
		assertPatchRejected(RecipeDTO.builder().recipeSource("x".repeat(256)), InvalidValueException.class);
		assertPatchRejected(RecipeDTO.builder().yieldAmount(BigDecimal.ZERO), InvalidValueException.class);
		assertPatchRejected(RecipeDTO.builder().yieldUnit("HANDFUL"), InvalidUnitException.class);
		recipe.setYieldAmount(null);
		recipe.setYieldUnit(null);
		assertPatchRejected(RecipeDTO.builder().yieldAmount(BigDecimal.TEN), InvalidUnitException.class);
	}

	@Test
	void shouldDisableRecipe(CapturedOutput output) {
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));

		assertThat(service.disableByOid(recipe.getOid())).isTrue();

		assertThat(recipe.isEnabled()).isFalse();
		verify(repo).saveAndFlush(recipe);
		assertOnlyLogged(output, RecipeServiceImpl.class, LogLevel.INFO, "Recipe " + recipe.getOid() + " disabled");
	}

	@Test
	void shouldChangeNothingWhenRecipeIsAlreadyDisabledOrUnknown(CapturedOutput output) {
		recipe.setEnabled(false);
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));

		assertThat(service.disableByOid(recipe.getOid())).isTrue();
		assertThat(service.disableByOid(UUID.randomUUID())).isFalse();

		verify(repo, never()).saveAndFlush(any());
		assertNothingLogged(output, RecipeServiceImpl.class);
	}

	private void givenRecipeIsUpdated() {
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));
		when(repo.saveAndFlush(recipe)).thenReturn(recipe);
		when(mapper.toDto(recipe)).thenReturn(recipeDto);
	}

	private void assertUpdateRejected(RecipeDTO input, Class<? extends Exception> exception, String message) {
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));

		assertThatThrownBy(() -> service.update(recipe.getOid(), input)).isInstanceOf(exception)
				.hasMessageContaining(message);

		assertRecipeIsUnchanged();
	}

	private void assertPatchRejected(RecipeDTO.RecipeDTOBuilder input, Class<? extends Exception> exception) {
		assertThatThrownBy(() -> service.patchByOid(recipe.getOid(), input.version(VERSION).build()))
				.isInstanceOf(exception);

		assertRecipeIsUnchanged();
	}

	private void assertRecipeIsUnchanged() {
		assertThat(recipe.getName()).isEqualTo("Lentil soup");
		assertThat(recipe.getDescription()).isEqualTo("Soup");
		assertThat(recipe.getServings()).isEqualTo(4);
		assertThat(recipe.getUpdated()).isNull();
		assertThat(recipe.getIngredients()).extracting(RecipeIngredient::getFoodOid).containsExactly(LENTILS);
		verify(repo, never()).saveAndFlush(any());
	}

	@ParameterizedTest
	@CsvSource({ "1, PORTION, 105.00, 5.00", "2.5, PORTION, 262.50, 12.50", "0, PORTION, 0.00, 0.00" })
	void shouldCalculateNutritionOfPortions(BigDecimal amount, String unit, String calories, String proteins) {
		givenRecipeWithTwoIngredients(values("400.00", "20.00", "1.00"), values("20.00", "0.00", "2.00"));

		NutritionValuesDTO result = service.calculateNutrition(recipe.getOid(), amount, unit);

		assertThat(result.getCalories()).isEqualTo(calories);
		assertThat(result.getProteins()).isEqualTo(proteins);
		verify(calculationService, never()).convert(any(), any(), any());
	}

	@Test
	void shouldCalculateNutritionOfAmountConvertedIntoYieldUnit() {
		givenRecipeWithTwoIngredients(values("400.00", "20.00", "1.00"), values("20.00", "0.00", "2.00"));
		when(calculationService.convert(new BigDecimal("0.4"), "KILOGRAM", "GRAM")).thenReturn(new BigDecimal("400"));

		NutritionValuesDTO result = service.calculateNutrition(recipe.getOid(), new BigDecimal("0.4"), "KILOGRAM");

		assertThat(result).isEqualTo(NutritionValuesDTO.builder().calories(new BigDecimal("140.00"))
				.proteins(new BigDecimal("6.67")).carbs(new BigDecimal("1.00")).fat(new BigDecimal("1.00"))
				.fiber(new BigDecimal("1.00")).build());
	}

	@Test
	void shouldReturnNullForNutrientThatIsUnknownForOneIngredient() {
		NutritionValuesDTO unknownProteins = values("20.00", null, "2.00");
		givenRecipeWithTwoIngredients(values("400.00", "20.00", "1.00"), unknownProteins);

		NutritionValuesDTO result = service.calculateNutrition(recipe.getOid(), BigDecimal.ONE, "PORTION");

		assertThat(result.getProteins()).isNull();
		assertThat(result.getCalories()).isEqualTo("105.00");
		assertThat(result.getFiber()).isEqualTo("0.75");
	}

	@Test
	void shouldCalculateNutritionOfDisabledRecipe() {
		givenRecipeWithTwoIngredients(values("400.00", "20.00", "1.00"), values("20.00", "0.00", "2.00"));
		recipe.setEnabled(false);

		assertThat(service.calculateNutrition(recipe.getOid(), BigDecimal.ONE, "PORTION").getCalories())
				.isEqualTo("105.00");
	}

	@Test
	void shouldThrowUnconvertibleUnitWhenRecipeWithoutYieldIsNotMeasuredInPortions() {
		recipe.setYieldAmount(null);
		recipe.setYieldUnit(null);
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));
		when(unitService.findUnitByName("GRAM")).thenReturn(Optional.of(new UnitDTO()));

		assertThatThrownBy(() -> service.calculateNutrition(recipe.getOid(), BigDecimal.ONE, "GRAM"))
				.isInstanceOf(UnconvertibleUnitException.class)
				.hasMessage("Cannot convert GRAM into PORTION: the recipe has no yield, only PORTION can be used");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = "HANDFUL")
	void shouldThrowInvalidUnitWhenCalculatingRecipeWithoutYieldForUnknownUnit(String unit) {
		recipe.setYieldAmount(null);
		recipe.setYieldUnit(null);
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));

		assertThatThrownBy(() -> service.calculateNutrition(recipe.getOid(), BigDecimal.ONE, unit))
				.isInstanceOf(InvalidUnitException.class).hasMessage("Invalid unit: " + unit);
	}

	@ParameterizedTest
	@CsvSource({ ", missing", "-1, too small" })
	void shouldRejectMissingAndNegativeAmountWhenCalculatingNutrition(BigDecimal amount, String problem) {
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));

		assertThatThrownBy(() -> service.calculateNutrition(recipe.getOid(), amount, "PORTION"))
				.isInstanceOf(InvalidValueException.class)
				.hasMessage("Invalid amount: the value is " + problem + ", it must be at least 0");
	}

	@Test
	void shouldThrowUnknownRecipeWhenCalculatingNutrition() {
		UUID unknown = UUID.randomUUID();

		assertThatThrownBy(() -> service.calculateNutrition(unknown, BigDecimal.ONE, "PORTION"))
				.isInstanceOf(UnknownRecipeException.class).hasMessage("Unknown recipe: " + unknown);
		assertThatThrownBy(() -> service.calculateNutrition(null, BigDecimal.ONE, "PORTION"))
				.isInstanceOf(UnknownRecipeException.class);
	}

	/** Four portions, 1200 GRAM. */
	private void givenRecipeWithTwoIngredients(NutritionValuesDTO lentils, NutritionValuesDTO onion) {
		recipe.addIngredient(ingredient(ONION, 1));
		when(repo.findById(recipe.getOid())).thenReturn(Optional.of(recipe));
		when(calculationService.calculateNutrition(LENTILS, "RAW", new BigDecimal("250.00"), "GRAM")).thenReturn(lentils);
		when(calculationService.calculateNutrition(ONION, "RAW", new BigDecimal("250.00"), "GRAM")).thenReturn(onion);
	}

	private static NutritionValuesDTO values(String calories, String proteins, String others) {
		BigDecimal other = new BigDecimal(others);
		return NutritionValuesDTO.builder().calories(new BigDecimal(calories))
				.proteins(proteins == null ? null : new BigDecimal(proteins)).carbs(other).fat(other).fiber(other).build();
	}

	private void assertInsertRejected(RecipeDTO input, Class<? extends Exception> exception, String message) {
		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(exception).hasMessageContaining(message);
		verify(repo, never()).saveAndFlush(any());
	}

	private static Arguments invalid(Consumer<RecipeDTO> change, String message) {
		return Arguments.of(change, message);
	}

	/** A valid recipe with a new ingredient, or with the given ones. */
	private static RecipeDTO input(RecipeIngredientDTO... ingredients) {
		List<RecipeIngredientDTO> list = ingredients.length == 0 ? List.of(ingredientDto(null, LENTILS))
				: Arrays.asList(ingredients);
		return RecipeDTO.builder().oid(UUID.randomUUID()).name("Lentil soup").description("New soup")
				.instructions("Cook it slowly").servings(6).yieldAmount(new BigDecimal("1500.00")).yieldUnit("GRAM")
				.recipeSource("Aunt").ingredients(new ArrayList<>(list)).version(VERSION).build();
	}

	private static RecipeIngredientDTO ingredientDto(UUID oid, UUID foodOid) {
		return RecipeIngredientDTO.builder().oid(oid).foodOid(foodOid).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal("250.00")).build();
	}

	private static RecipeIngredient ingredient(UUID foodOid, int position) {
		return RecipeIngredient.builder().oid(UUID.randomUUID()).foodOid(foodOid).position(position)
				.preparationState("RAW").unit("GRAM").amount(new BigDecimal("250.00")).version(1).build();
	}
}
