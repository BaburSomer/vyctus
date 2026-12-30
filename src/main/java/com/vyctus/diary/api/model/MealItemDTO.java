package com.vyctus.diary.api.model;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class MealItemDTO {

	private UUID       oid;
	private UUID       mealOid;
	private UUID       recipeOid;
	private UUID       foodOid;
	/** Required for a food, null for a recipe. */
	private String     preparationState;
	private String     unit;
	private BigDecimal amount;
	private String     amountSource;
	/** Calculated; the value of the client is used only when the calculation is not possible. */
	private BigDecimal calories;

	/* Audit fields */
	private Integer version;
}
