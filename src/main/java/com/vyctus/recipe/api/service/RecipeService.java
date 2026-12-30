/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.nutrition.api.model.NutritionValuesDTO;
import com.vyctus.recipe.api.model.RecipeDTO;

/**
 * Recipe is the aggregate root of the recipe module: its ingredients are read and written through this service only.
 * Recipes are shared by all users.
 *
 * Every method that saves a name normalizes it: one space between the words, and every word starts with a capital letter
 * (i becomes İ, a typed capital I stays). Names are unique without regard to case, and i, ı, I and İ count as the same
 * letter.
 *
 * When two transactions write the same name at the same moment, both can pass the check of the name; the second one then
 * fails with a DataIntegrityViolationException instead of a RecipeNameAlreadyUsedException.
 */
public interface RecipeService {

	/** Enabled recipes, ordered by name. */
	List<RecipeDTO> listRecipes();

	/** Finds disabled recipes as well. */
	Optional<RecipeDTO> findRecipeByOid(UUID oid);

	/** true when the recipe exists and is enabled. */
	boolean isValidRecipe(UUID oid);

	/**
	 * Nutrition values of an amount of the finished dish: the sum of the ingredients, divided by the servings for the unit
	 * PORTION and by the yield for every other unit. A nutrient that is unknown for one ingredient is null. Disabled recipes
	 * are calculated as well.
	 *
	 * @throws com.vyctus.recipe.api.exception.UnknownRecipeException                for an unknown recipe
	 * @throws com.vyctus.common.api.exception.InvalidValueException                for a missing or negative amount
	 * @throws com.vyctus.nutrition.api.exception.InvalidUnitException               for an unknown or missing unit
	 * @throws com.vyctus.nutrition.api.exception.UnconvertibleUnitException         when the recipe has no yield, or the unit
	 *         or the unit of an ingredient cannot be converted
	 * @throws com.vyctus.nutrition.api.exception.MissingNutritionProfileException   when a food has lost its profile
	 */
	NutritionValuesDTO calculateNutrition(UUID recipeOid, BigDecimal amount, String unit);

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

	/**
	 * Replaces the recipe and its ingredients; the values are checked like in insert. An ingredient is matched by its oid:
	 * a matched one is changed, one without oid is added, one missing in the DTO is removed, and all take the order of the
	 * list. References to nutrition that did not change are not checked again. The DTO must carry the current version of the
	 * recipe, otherwise a StaleVersionException is thrown; every accepted update raises it.
	 *
	 * Repeated ingredient oids are ignored. Unknown ones are ignored when no ingredient of the recipe is missing. An update
	 * that would leave the recipe without ingredients changes nothing and returns the stored recipe. Without an enabled
	 * state the stored one is kept.
	 *
	 * @throws com.vyctus.recipe.api.exception.UnknownRecipeIngredientException for an unknown ingredient oid while an
	 *         ingredient of the recipe is missing
	 */
	Optional<RecipeDTO> update(UUID oid, RecipeDTO recipe);

	/**
	 * Changes only the non-null fields of the recipe itself, also the enabled state; ingredients are ignored, they change
	 * through update. The DTO must carry the current version, otherwise a StaleVersionException is thrown. A yield amount or
	 * unit that is missing is taken from the stored recipe; only update can remove the yield.
	 */
	Optional<RecipeDTO> patchByOid(UUID oid, RecipeDTO recipe);

	/** Recipes are never deleted, because meals refer to them; returns false when the recipe does not exist. */
	boolean disableByOid(UUID oid);
}
