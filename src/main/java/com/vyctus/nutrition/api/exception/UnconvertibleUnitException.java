package com.vyctus.nutrition.api.exception;

/**
 * Thrown when an amount cannot be converted from one unit into another, neither generically nor through a
 * food-specific conversion row.
 */
public class UnconvertibleUnitException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String fromUnit;
	private final String toUnit;

	public UnconvertibleUnitException(String fromUnit, String toUnit) {
		super("Cannot convert " + fromUnit + " into " + toUnit);
		this.fromUnit = fromUnit;
		this.toUnit   = toUnit;
	}

	public String getFromUnit() {
		return fromUnit;
	}

	public String getToUnit() {
		return toUnit;
	}
}
