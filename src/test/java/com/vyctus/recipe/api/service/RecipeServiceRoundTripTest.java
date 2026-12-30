/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.api.exception.MissingNutritionProfileException;
import com.vyctus.nutrition.api.exception.UnconvertibleUnitException;
import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.model.NutritionValuesDTO;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.recipe.api.exception.RecipeNameAlreadyUsedException;
import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;

import jakarta.persistence.EntityManager;

/**
 * Inserts and read-change-write round trips through the real services and PostgreSQL (GitHub issue #35).
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class RecipeServiceRoundTripTest {

	@Autowired
	private RecipeService recipeService;

	@Autowired
	private FoodService foodService;

	@Autowired
	private EntityManager em;

	private UUID butter;
	private UUID flour;

	@BeforeEach
	void setUp() {
		this.butter = insertFood("Round trip butter");
		this.flour  = insertFood("Round trip flour");
		flushAndClear();
	}

	@Test
	void shouldInsertRecipeWithSameFoodTwiceInGivenOrder() {
		RecipeDTO found = insertAndReadBack();

		assertThat(found.getEnabled()).isTrue();
		assertThat(found.getVersion()).isZero();
		assertThat(found.getYieldAmount()).isEqualByComparingTo("450");
		assertThat(found.getIngredients()).extracting(RecipeIngredientDTO::getFoodOid)
				.containsExactly(butter, flour, butter);
		assertThat(found.getIngredients()).extracting(RecipeIngredientDTO::getRecipeOid).containsOnly(found.getOid());
		assertThat(recipeService.isValidRecipe(found.getOid())).isTrue();
	}

	@Test
	void shouldInsertCopyWithNewOidsWithoutChangingTheOriginal() {
		RecipeDTO original = insertAndReadBack();
		RecipeDTO copy = recipeService.findRecipeByOid(original.getOid()).orElseThrow();
		flushAndClear();
		copy.setName("Copied shortbread");

		RecipeDTO inserted = recipeService.insert(copy);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(original.getOid());
		assertThat(recipeService.findRecipeByOid(original.getOid())).contains(original);
		assertThat(recipeService.findRecipeByOid(inserted.getOid()).orElseThrow().getIngredients()).hasSize(3);
	}

	@Test
	void shouldReorderReplaceAndRemoveIngredients() {
		RecipeDTO recipe = insertAndReadBack();
		RecipeIngredientDTO first = recipe.getIngredients().get(0);
		RecipeIngredientDTO second = recipe.getIngredients().get(1);
		second.setAmount(new BigDecimal("350.00"));
		recipe.setIngredients(new ArrayList<>(List.of(ingredient(flour, "10.00"), second, first)));

		RecipeDTO updated = recipeService.update(recipe.getOid(), recipe).orElseThrow();
		flushAndClear();

		RecipeDTO found = recipeService.findRecipeByOid(recipe.getOid()).orElseThrow();
		assertThat(found.getIngredients()).extracting(RecipeIngredientDTO::getFoodOid)
				.containsExactly(flour, flour, butter);
		assertThat(found.getIngredients().subList(1, 3)).extracting(RecipeIngredientDTO::getOid)
				.containsExactly(second.getOid(), first.getOid());
		assertThat(found.getIngredients().get(1).getAmount()).isEqualByComparingTo("350");
		assertThat(updated).isEqualTo(found);
	}

	@Test
	void shouldRaiseVersionOnceWhenOnlyIngredientsChange() {
		RecipeDTO recipe = insertAndReadBack();
		recipe.getIngredients().remove(2);
		recipe.getIngredients().add(ingredient(flour, "5.00"));

		RecipeDTO updated = recipeService.update(recipe.getOid(), recipe).orElseThrow();
		flushAndClear();

		assertThat(updated.getVersion()).isEqualTo(recipe.getVersion() + 1)
				.isEqualTo(recipeService.findRecipeByOid(recipe.getOid()).orElseThrow().getVersion());
	}

	@Test
	void shouldReturnStoredVersionAfterPatch() {
		RecipeDTO recipe = insertAndReadBack();

		RecipeDTO patched = recipeService
				.patchByOid(recipe.getOid(), RecipeDTO.builder().servings(8).version(recipe.getVersion()).build())
				.orElseThrow();
		flushAndClear();

		assertThat(patched.getVersion()).isEqualTo(recipe.getVersion() + 1);
		assertThat(recipeService.findRecipeByOid(recipe.getOid())).contains(patched);
	}

	@Test
	void shouldRejectUpdateFromOutdatedCopy() {
		RecipeDTO mine = insertAndReadBack();
		RecipeDTO theirs = recipeService.findRecipeByOid(mine.getOid()).orElseThrow();
		flushAndClear();
		theirs.getIngredients().remove(2);
		recipeService.update(theirs.getOid(), theirs);
		flushAndClear();

		assertThatThrownBy(() -> recipeService.update(mine.getOid(), mine)).isInstanceOf(StaleVersionException.class);
	}

	@Test
	void shouldUpdateRecipeAfterItsFoodWasDisabled() {
		RecipeDTO recipe = insertAndReadBack();
		foodService.disableByOid(butter);
		flushAndClear();
		recipe.setDescription("Still editable");

		assertThat(recipeService.update(recipe.getOid(), recipe)).isPresent();
		flushAndClear();

		assertThat(recipeService.findRecipeByOid(recipe.getOid()).orElseThrow().getDescription())
				.isEqualTo("Still editable");
	}

	@Test
	void shouldDisableRecipeWithoutDeletingIt() {
		RecipeDTO recipe = insertAndReadBack();
		assertThat(recipeService.listRecipes()).extracting(RecipeDTO::getOid).contains(recipe.getOid());

		assertThat(recipeService.disableByOid(recipe.getOid())).isTrue();
		flushAndClear();

		assertThat(recipeService.isValidRecipe(recipe.getOid())).isFalse();
		assertThat(recipeService.listRecipes()).extracting(RecipeDTO::getOid).doesNotContain(recipe.getOid());
		assertThat(recipeService.findRecipeByOid(recipe.getOid())).isPresent();
	}

	@Test
	void shouldKeepSmallestAcceptedValues() {
		RecipeDTO input = shortbread();
		input.setServings(1);
		input.setYieldAmount(new BigDecimal("0.01"));
		input.getIngredients().get(0).setAmount(new BigDecimal("0.01"));

		UUID oid = recipeService.insert(input).getOid();
		flushAndClear();

		RecipeDTO found = recipeService.findRecipeByOid(oid).orElseThrow();
		assertThat(found.getYieldAmount()).isEqualByComparingTo("0.01");
		assertThat(found.getIngredients().get(0).getAmount()).isEqualByComparingTo("0.01");
	}

	@Test
	void shouldReturnAmountsAsTheyAreStored() {
		RecipeDTO input = shortbread();
		input.setYieldAmount(new BigDecimal("450.125"));
		input.getIngredients().get(0).setAmount(new BigDecimal("1.005"));

		RecipeDTO inserted = recipeService.insert(input);
		flushAndClear();
		assertThat(inserted.getYieldAmount()).isEqualTo("450.13");
		assertThat(inserted.getIngredients().get(0).getAmount()).isEqualTo("1.01");
		assertThat(recipeService.findRecipeByOid(inserted.getOid())).contains(inserted);

		inserted.setYieldAmount(new BigDecimal("500.115"));
		inserted.getIngredients().get(0).setAmount(new BigDecimal("2.005"));
		inserted.getIngredients().add(ingredient(flour, "3.005"));
		RecipeDTO updated = recipeService.update(inserted.getOid(), inserted).orElseThrow();
		flushAndClear();
		assertThat(updated.getIngredients()).extracting(RecipeIngredientDTO::getAmount)
				.contains(new BigDecimal("2.01"), new BigDecimal("3.01"));
		assertThat(recipeService.findRecipeByOid(inserted.getOid())).contains(updated);

		RecipeDTO patched = recipeService.patchByOid(inserted.getOid(),
				RecipeDTO.builder().yieldAmount(new BigDecimal("600.005")).version(updated.getVersion()).build()).orElseThrow();
		flushAndClear();
		assertThat(patched.getYieldAmount()).isEqualTo("600.01");
		assertThat(recipeService.findRecipeByOid(inserted.getOid())).contains(patched);
	}

	@Test
	void shouldRejectSecondRecipeWithSameName() {
		insertAndReadBack();

		assertThatThrownBy(() -> recipeService.insert(shortbread())).isInstanceOf(RecipeNameAlreadyUsedException.class);
	}

	@Test
	void shouldRejectIngredientWithoutProfileOrConversion() {
		RecipeDTO boiled = shortbread();
		boiled.getIngredients().get(0).setPreparationState("BOILED");
		RecipeDTO piece = shortbread();
		piece.getIngredients().get(0).setUnit("PIECE");

		assertThatThrownBy(() -> recipeService.insert(boiled)).isInstanceOf(MissingNutritionProfileException.class);
		assertThatThrownBy(() -> recipeService.insert(piece)).isInstanceOf(UnconvertibleUnitException.class);
	}

	@Test
	void shouldCalculateNutritionOfDisabledRecipe() {
		RecipeDTO recipe = insertAndReadBack(); // 510 GRAM with 1836 calories
		recipeService.disableByOid(recipe.getOid());
		flushAndClear();

		assertThat(recipeService.calculateNutrition(recipe.getOid(), new BigDecimal("2"), "PORTION").getCalories())
				.isEqualTo("306.00");
		NutritionValuesDTO values = recipeService.calculateNutrition(recipe.getOid(), new BigDecimal("0.225"), "KILOGRAM");
		assertThat(values.getCalories()).isEqualTo("918.00");
		assertThat(values.getProteins()).isNull();
		assertThatThrownBy(() -> recipeService.calculateNutrition(recipe.getOid(), BigDecimal.ONE, "CUP"))
				.isInstanceOf(UnconvertibleUnitException.class);
	}

	private RecipeDTO insertAndReadBack() {
		UUID oid = recipeService.insert(shortbread()).getOid();
		flushAndClear();
		RecipeDTO found = recipeService.findRecipeByOid(oid).orElseThrow();
		flushAndClear();
		return found;
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}

	private RecipeDTO shortbread() {
		return RecipeDTO.builder().name("Round trip shortbread").servings(12).yieldAmount(new BigDecimal("450.00"))
				.yieldUnit("GRAM").ingredients(new ArrayList<>(List.of(ingredient(butter, "200.00"),
						ingredient(flour, "300.00"), ingredient(butter, "10.00"))))
				.build();
	}

	private static RecipeIngredientDTO ingredient(UUID foodOid, String amount) {
		return RecipeIngredientDTO.builder().foodOid(foodOid).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal(amount)).build();
	}

	private UUID insertFood(String name) {
		FoodNutritionProfileDTO raw = FoodNutritionProfileDTO.builder().prepState("RAW")
				.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal("360.00")).build();
		return foodService.insert(FoodDTO.builder().foodCategory("GRAINS_CEREALS").name(name)
				.nutritionProfiles(new ArrayList<>(List.of(raw))).build()).getOid();
	}
}
