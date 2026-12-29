package com.vyctus.nutrition.api.exception;

/**
 * Thrown when a unit is unknown or disabled in the nutrition module, or is not allowed in its place.
 */
public class InvalidUnitException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String unit;

	public InvalidUnitException(String unit) {
		super("Invalid unit: " + unit);
		this.unit = unit;
	}

	/** For a unit that exists but is not allowed here; the explanation says what is allowed. */
	public InvalidUnitException(String unit, String explanation) {
		super("Invalid unit: " + unit + ", " + explanation);
		this.unit = unit;
	}

	public String getUnit() {
		return unit;
	}
}
