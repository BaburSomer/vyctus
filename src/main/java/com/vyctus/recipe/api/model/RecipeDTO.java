/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.model;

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
public class RecipeDTO {

	private UUID       oid;
	private String     name;
	private String     description;
	private String     instructions;
	private Integer    servings;
	private BigDecimal yieldAmount;
	/** Unit of the yield; amount and unit are given together or not at all. */
	private String     yieldUnit;
	private String     recipeSource;
	/** null: a new recipe is enabled, an update or patch keeps the stored state. */
	private Boolean    enabled;
	/** In the order in which they are shown. */
	@Builder.Default
	private List<RecipeIngredientDTO> ingredients = new ArrayList<>();

	/* Audit fields */
	private Integer version;
}
