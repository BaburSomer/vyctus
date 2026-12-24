package com.vyctus.nutrition.api.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FoodNutritionProfileDTO {

	private UUID       foodOid;
	private String     prepState;
	private BigDecimal refAmount;
	private String     refUnit;
	private BigDecimal calories;
	private BigDecimal proteins;
	private BigDecimal carbs;
	private BigDecimal fat;
	private BigDecimal fiber;
	private String     dataSource;
	@Builder.Default
	private List<FoodUnitConversionDTO> unitConversions = new ArrayList<>();

	/* Audit fields */
	private Integer version;
}
