/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.internal.entity.RecipeIngredient;

@Mapper(componentModel = "spring")
public interface RecipeIngredientMapper {

	/** Recipe and position are set by the recipe that takes the ingredient. */
	@Mapping(target = "recipe", ignore = true)
	@Mapping(target = "position", ignore = true)
	@Mapping(target = "created", ignore = true)
	@Mapping(target = "createdBy", ignore = true)
	@Mapping(target = "updated", ignore = true)
	@Mapping(target = "updatedBy", ignore = true)
	RecipeIngredient toEntity(RecipeIngredientDTO dto);

	@Mapping(target = "recipeOid", source = "recipe.oid")
	RecipeIngredientDTO toDto(RecipeIngredient entity);
}
