package com.vyctus.nutrition.api.exception;

/**
 * Thrown when a unit is unknown or disabled in the nutrition module.
 */
public class InvalidUnitException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String unit;

	public InvalidUnitException(String unit) {
		super("Invalid unit: " + unit);
		this.unit = unit;
	}

	public String getUnit() {
		return unit;
	}
}
