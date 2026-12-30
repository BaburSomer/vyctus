package com.vyctus.nutrition.api.exception;

/**
 * Thrown when a preparation state is unknown or disabled in the nutrition module.
 */
public class InvalidPreparationStateException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String preparationState;

	public InvalidPreparationStateException(String preparationState) {
		super("Invalid preparation state: " + preparationState);
		this.preparationState = preparationState;
	}

	/** The explanation names the field and says what is allowed. */
	public InvalidPreparationStateException(String preparationState, String explanation) {
		super("Invalid preparation state: " + preparationState + ", " + explanation);
		this.preparationState = preparationState;
	}

	public String getPreparationState() {
		return preparationState;
	}
}
