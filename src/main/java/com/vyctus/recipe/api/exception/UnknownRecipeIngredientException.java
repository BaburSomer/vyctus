/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.exception;

import java.util.List;
import java.util.UUID;

/**
 * Thrown when a recipe update contains ingredient oids that do not belong to the recipe while ingredients of the recipe
 * are missing.
 */
public class UnknownRecipeIngredientException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final UUID       recipeOid;
	private final List<UUID> ingredientOids;

	public UnknownRecipeIngredientException(UUID recipeOid, List<UUID> ingredientOids) {
		super("Unknown ingredients for recipe " + recipeOid + ": " + ingredientOids);
		this.recipeOid      = recipeOid;
		this.ingredientOids = List.copyOf(ingredientOids);
	}

	public UUID getRecipeOid() {
		return recipeOid;
	}

	public List<UUID> getIngredientOids() {
		return ingredientOids;
	}
}
