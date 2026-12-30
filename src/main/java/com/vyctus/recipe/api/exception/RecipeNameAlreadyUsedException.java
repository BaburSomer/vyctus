/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.exception;

/**
 * Thrown when the given name belongs to another recipe, also when that recipe is disabled. The message does not contain
 * the name, because it is free text of a user (#75).
 */
public class RecipeNameAlreadyUsedException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String name;

	public RecipeNameAlreadyUsedException(String name) {
		super("The name is already used by another recipe");
		this.name = name;
	}

	public String getName() {
		return name;
	}
}
