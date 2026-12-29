/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.exception;

/**
 * Thrown when a food has more than one nutrition profile for the same preparation state.
 */
public class DuplicateNutritionProfileException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String preparationState;

	public DuplicateNutritionProfileException(String preparationState) {
		super("Duplicate nutrition profile: the preparation state " + preparationState
				+ " is used more than once, a food has at most one profile per preparation state");
		this.preparationState = preparationState;
	}

	public String getPreparationState() {
		return preparationState;
	}
}
