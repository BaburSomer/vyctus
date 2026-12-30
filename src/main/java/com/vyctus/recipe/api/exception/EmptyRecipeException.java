/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.exception;

/**
 * Thrown when a recipe without ingredients is inserted.
 */
public class EmptyRecipeException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	public EmptyRecipeException() {
		super("A recipe must have at least one ingredient");
	}
}
