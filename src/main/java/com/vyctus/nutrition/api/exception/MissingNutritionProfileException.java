package com.vyctus.nutrition.api.exception;

import java.util.UUID;

/**
 * Thrown when a food has no nutrition profile for the requested preparation state.
 */
public class MissingNutritionProfileException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final UUID   foodOid;
	private final String preparationState;

	public MissingNutritionProfileException(UUID foodOid, String preparationState) {
		super("Food " + foodOid + " has no nutrition profile for preparation state " + preparationState);
		this.foodOid          = foodOid;
		this.preparationState = preparationState;
	}

	public UUID getFoodOid() {
		return foodOid;
	}

	public String getPreparationState() {
		return preparationState;
	}
}
