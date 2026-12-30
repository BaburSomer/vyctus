/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.recipe.api.model.RecipeDTO;

/**
 * Recipe is the aggregate root of the recipe module: its ingredients are read and written through this service only.
 * Recipes are shared by all users.
 */
public interface RecipeService {

	/** Enabled recipes, ordered by name. */
	List<RecipeDTO> listRecipes();

	/** Finds disabled recipes as well. */
	Optional<RecipeDTO> findRecipeByOid(UUID oid);

	/** true when the recipe exists and is enabled. */
	boolean isValidRecipe(UUID oid);

	/**
	 * Saves a new recipe; oid and version of the DTO and its ingredients are ignored. The ingredients keep the order of the
	 * list, and the same food may appear more than once. Without an enabled state the recipe is enabled.
	 *
	 * @throws com.vyctus.common.api.exception.InvalidValueException                for a missing value or one out of range
	 * @throws com.vyctus.recipe.api.exception.RecipeNameAlreadyUsedException        when another recipe has the name
	 * @throws com.vyctus.recipe.api.exception.EmptyRecipeException                  without ingredients
	 * @throws com.vyctus.nutrition.api.exception.UnknownFoodException               for an unknown or disabled food
	 * @throws com.vyctus.nutrition.api.exception.InvalidPreparationStateException   for an unknown preparation state
	 * @throws com.vyctus.nutrition.api.exception.InvalidUnitException               for an unknown unit, a yield amount
	 *         without a unit, or PORTION as yield unit
	 * @throws com.vyctus.nutrition.api.exception.MissingNutritionProfileException   when the food has no nutrition profile
	 *         for the preparation state
	 * @throws com.vyctus.nutrition.api.exception.UnconvertibleUnitException         when the unit cannot be converted into
	 *         the unit of the nutrition profile
	 */
	RecipeDTO insert(RecipeDTO recipe);
}
