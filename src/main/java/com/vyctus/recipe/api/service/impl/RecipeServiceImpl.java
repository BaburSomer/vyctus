/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.common.validation.ValueRange;
import com.vyctus.nutrition.api.exception.InvalidPreparationStateException;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.exception.UnknownFoodException;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.nutrition.api.service.NutritionCalculationService;
import com.vyctus.nutrition.api.service.PreparationStateService;
import com.vyctus.nutrition.api.service.UnitService;
import com.vyctus.recipe.api.exception.EmptyRecipeException;
import com.vyctus.recipe.api.exception.RecipeNameAlreadyUsedException;
import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.api.service.RecipeService;
import com.vyctus.recipe.internal.entity.Recipe;
import com.vyctus.recipe.internal.entity.RecipeIngredient;
import com.vyctus.recipe.internal.mapper.RecipeMapper;
import com.vyctus.recipe.internal.repository.RecipeRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class RecipeServiceImpl implements RecipeService {

	private static final ValueRange SERVINGS = ValueRange.between("1", "999");
	private static final ValueRange AMOUNT   = ValueRange.between("0.01", "99999.99");

	private static final int NAME_MAX_LENGTH   = 100;
	private static final int SOURCE_MAX_LENGTH = 255;

	private static final String PORTION = "PORTION";

	private final RecipeRepository            repo;
	private final RecipeMapper                mapper;
	private final FoodService                 foodService;
	private final PreparationStateService     preparationStateService;
	private final UnitService                 unitService;
	private final NutritionCalculationService calculationService;

	public RecipeServiceImpl(RecipeRepository repo, RecipeMapper mapper, FoodService foodService,
			PreparationStateService preparationStateService, UnitService unitService,
			NutritionCalculationService calculationService) {
		this.repo                    = repo;
		this.mapper                  = mapper;
		this.foodService             = foodService;
		this.preparationStateService = preparationStateService;
		this.unitService             = unitService;
		this.calculationService      = calculationService;
	}

	@Override
	public List<RecipeDTO> listRecipes() {
		return repo.listEnabledRecipes().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<RecipeDTO> findRecipeByOid(UUID oid) {
		return repo.findById(oid).map(mapper::toDto);
	}

	@Override
	public boolean isValidRecipe(UUID oid) {
		return oid != null && repo.findById(oid).map(Recipe::isEnabled).orElse(false);
	}

	@Override
	public RecipeDTO insert(RecipeDTO dto) {
		String name = checkName(dto.getName(), null);
		requireSource(dto.getRecipeSource());
		requireServings(dto.getServings());
		requireYield(dto.getYieldAmount(), dto.getYieldUnit());
		List<RecipeIngredientDTO> ingredients = ingredientsOf(dto);
		if (ingredients.isEmpty()) {
			throw new EmptyRecipeException();
		}
		requireEntries(ingredients);
		for (int i = 0; i < ingredients.size(); i++) {
			requireAmount(i, ingredients.get(i));
			requireCalculable(ingredients.get(i));
		}

		Recipe recipe = mapper.toEntity(dto);
		recipe.setName(name);
		// An insert always creates new rows: the database identity of the DTO is ignored, also in the ingredients.
		recipe.setOid(null);
		recipe.setVersion(null);
		recipe.getIngredients().forEach(RecipeServiceImpl::resetIdentity);

		Recipe saved = repo.saveAndFlush(recipe); // a constraint error must come before the log line
		log.info("Recipe {} inserted", saved.getOid());
		return mapper.toDto(saved);
	}

	/** The trimmed name; it must not belong to a recipe other than the given one (null for a new recipe). */
	private String checkName(String name, UUID recipeOid) {
		String trimmed = name == null ? "" : name.strip();
		if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
			throw new InvalidValueException("name", "it must have 1 to " + NAME_MAX_LENGTH + " characters");
		}
		if (repo.retrieveOidForName(trimmed).filter(oid -> !oid.equals(recipeOid)).isPresent()) {
			throw new RecipeNameAlreadyUsedException(trimmed);
		}
		return trimmed;
	}

	private void requireYield(BigDecimal amount, String unit) {
		if (amount == null && unit == null) {
			return;
		}
		if (unit == null) {
			throw new InvalidUnitException(null, "yieldUnit is missing: give yieldAmount and yieldUnit together or not at all");
		}
		if (PORTION.equals(unit)) {
			throw new InvalidUnitException(unit, "yieldUnit must not be PORTION, use servings for the number of portions");
		}
		if (!unitService.isValidUnit(unit)) {
			throw new InvalidUnitException(unit);
		}
		AMOUNT.require("yieldAmount", amount);
	}

	/** The references exist, and the nutrition values can be calculated (decision D2 of #35). */
	private void requireCalculable(RecipeIngredientDTO ingredient) {
		if (!foodService.isValidFood(ingredient.getFoodOid())) {
			throw new UnknownFoodException(ingredient.getFoodOid());
		}
		if (!preparationStateService.isValidPreparationState(ingredient.getPreparationState())) {
			throw new InvalidPreparationStateException(ingredient.getPreparationState());
		}
		if (!unitService.isValidUnit(ingredient.getUnit())) {
			throw new InvalidUnitException(ingredient.getUnit());
		}
		calculationService.calculateNutrition(ingredient.getFoodOid(), ingredient.getPreparationState(),
				ingredient.getAmount(), ingredient.getUnit());
	}

	private static List<RecipeIngredientDTO> ingredientsOf(RecipeDTO dto) {
		return dto.getIngredients() == null ? List.of() : dto.getIngredients();
	}

	private static void requireSource(String source) {
		if (source != null && source.length() > SOURCE_MAX_LENGTH) {
			throw new InvalidValueException("recipeSource", "it must have at most " + SOURCE_MAX_LENGTH + " characters");
		}
	}

	private static void requireServings(Integer servings) {
		SERVINGS.require("servings", servings == null ? null : BigDecimal.valueOf(servings));
	}

	private static void requireEntries(List<RecipeIngredientDTO> ingredients) {
		for (int i = 0; i < ingredients.size(); i++) {
			if (ingredients.get(i) == null) {
				throw new InvalidValueException("ingredients[" + i + "]",
						"the ingredient is missing, every entry of the list must be an ingredient");
			}
		}
	}

	private static void requireAmount(int index, RecipeIngredientDTO ingredient) {
		AMOUNT.require("ingredients[" + index + "].amount", ingredient.getAmount());
	}

	/** A new ingredient never takes the oid or version of the DTO. */
	private static void resetIdentity(RecipeIngredient ingredient) {
		ingredient.setOid(null);
		ingredient.setVersion(null);
	}
}
