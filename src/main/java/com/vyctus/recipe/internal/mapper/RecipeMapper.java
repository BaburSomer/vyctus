/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.mapper;

import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.internal.entity.Recipe;
import com.vyctus.recipe.internal.entity.RecipeIngredient;

@Mapper(componentModel = "spring", uses = RecipeIngredientMapper.class, builder = @Builder(disableBuilder = true))
public interface RecipeMapper {

	@Mapping(target = "created", ignore = true)
	@Mapping(target = "createdBy", ignore = true)
	@Mapping(target = "updated", ignore = true)
	@Mapping(target = "updatedBy", ignore = true)
	Recipe toEntity(RecipeDTO dto);

	RecipeDTO toDto(Recipe entity);

	@AfterMapping
	default void linkIngredients(@MappingTarget Recipe recipe) {
		int position = 0;
		for (RecipeIngredient ingredient : recipe.getIngredients()) {
			ingredient.setRecipe(recipe);
			ingredient.setPosition(position++);
		}
	}
}
