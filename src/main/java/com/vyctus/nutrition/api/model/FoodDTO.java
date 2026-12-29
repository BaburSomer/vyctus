package com.vyctus.nutrition.api.model;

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
public class FoodDTO {

	private UUID    oid;
	private String  foodCategory;
	private String  name;
	private String  alternateName;
	private String  description;
	/** null: a new food is enabled, an update or patch keeps the stored state. */
	private Boolean enabled;
	@Builder.Default
	private List<FoodNutritionProfileDTO> nutritionProfiles = new ArrayList<>();

	/* Audit fields */
	private Integer version;
}
