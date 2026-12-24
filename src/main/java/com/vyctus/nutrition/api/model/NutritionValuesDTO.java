package com.vyctus.nutrition.api.model;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Nutrition values of an amount of a food, 2 decimals (HALF_UP). A nutrient that the profile does not know is null.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NutritionValuesDTO {

	private BigDecimal calories;
	private BigDecimal proteins;
	private BigDecimal carbs;
	private BigDecimal fat;
	private BigDecimal fiber;
}
