package com.vyctus.nutrition.api.model;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FoodUnitConversionDTO {

	private UUID       foodOid;
	private String     prepState;
	private String     unit;
	private BigDecimal amount;
	private String     baseUnit;

	/* Audit fields */
	private Integer version;
}
