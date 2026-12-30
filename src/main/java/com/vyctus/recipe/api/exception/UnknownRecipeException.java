/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.exception;

import java.util.UUID;

/**
 * Thrown when a recipe oid does not belong to any recipe, or not to an enabled one where the recipe is newly used.
 */
public class UnknownRecipeException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final UUID recipeOid;

	public UnknownRecipeException(UUID recipeOid) {
		super("Unknown recipe: " + recipeOid);
		this.recipeOid = recipeOid;
	}

	public UUID getRecipeOid() {
		return recipeOid;
	}
}
