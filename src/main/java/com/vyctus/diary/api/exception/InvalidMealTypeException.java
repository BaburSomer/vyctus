/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.exception;

/**
 * Thrown when a meal type is not one of the meal types of the diary module.
 */
public class InvalidMealTypeException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String mealType;

	public InvalidMealTypeException(String mealType) {
		super("Invalid meal type: " + mealType);
		this.mealType = mealType;
	}

	public String getMealType() {
		return mealType;
	}
}
