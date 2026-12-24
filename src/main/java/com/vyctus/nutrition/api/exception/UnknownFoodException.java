package com.vyctus.nutrition.api.exception;

import java.util.UUID;

/**
 * Thrown when a food oid does not belong to any food of the nutrition module.
 */
public class UnknownFoodException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final UUID foodOid;

	public UnknownFoodException(UUID foodOid) {
		super("Unknown food: " + foodOid);
		this.foodOid = foodOid;
	}

	public UUID getFoodOid() {
		return foodOid;
	}
}
