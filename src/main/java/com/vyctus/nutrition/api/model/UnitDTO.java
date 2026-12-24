package com.vyctus.nutrition.api.model;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnitDTO {

	private String     name;
	private String     description;
	private String     unitType;
	private BigDecimal toBaseFactor;
	private boolean    enabled;
}
