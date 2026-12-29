/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.exception;

/**
 * Thrown when a nutrition profile has more than one conversion for the same unit.
 */
public class DuplicateUnitConversionException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String preparationState;
	private final String unit;

	public DuplicateUnitConversionException(String preparationState, String unit) {
		super("Duplicate unit conversion: the unit " + unit + " is used more than once in the profile " + preparationState
				+ ", a profile has at most one conversion per unit");
		this.preparationState = preparationState;
		this.unit             = unit;
	}

	public String getPreparationState() {
		return preparationState;
	}

	public String getUnit() {
		return unit;
	}
}
