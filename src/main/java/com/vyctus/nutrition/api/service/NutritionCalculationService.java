package com.vyctus.nutrition.api.service;

import java.math.BigDecimal;
import java.util.UUID;

import com.vyctus.nutrition.api.model.NutritionValuesDTO;

/**
 * Unit conversion and nutrition calculation, following the conversion rule of
 * docs/plans/42-unit-conversion-table.md.
 */
public interface NutritionCalculationService {

	/**
	 * Converts an amount of a food in a preparation state from one unit into another.
	 *
	 * @throws com.vyctus.nutrition.api.exception.InvalidUnitException        for an unknown or missing unit
	 * @throws com.vyctus.common.api.exception.InvalidValueException          for a missing or negative amount
	 * @throws com.vyctus.nutrition.api.exception.UnconvertibleUnitException  when no conversion path exists
	 */
	BigDecimal convert(UUID foodOid, String preparationState, BigDecimal amount, String fromUnit, String toUnit);

	/**
	 * Converts an amount without a food: the units are equal, or both are of the same type and have a factor to its base
	 * unit (e.g. KILOGRAM into GRAM). Checks and exceptions are those of the conversion with a food.
	 */
	BigDecimal convert(BigDecimal amount, String fromUnit, String toUnit);

	/**
	 * Nutrition values of an amount of a food in a preparation state. Amount and unit are checked like in convert.
	 *
	 * @throws com.vyctus.nutrition.api.exception.UnknownFoodException              for an unknown food
	 * @throws com.vyctus.nutrition.api.exception.MissingNutritionProfileException  when the food has no profile
	 *                                                                              for the preparation state
	 */
	NutritionValuesDTO calculateNutrition(UUID foodOid, String preparationState, BigDecimal amount, String unit);
}
