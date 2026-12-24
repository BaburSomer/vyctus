package com.vyctus.nutrition.internal.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;

/**
 * The unit conversions of a profile are a separate table; FoodService fills FoodNutritionProfileDTO.unitConversions.
 */
@Mapper(componentModel = "spring")
public interface FoodNutritionProfileMapper {

	@Mapping(target = "id.foodOid", source = "foodOid")
	@Mapping(target = "id.prepState", source = "prepState")
	@Mapping(target = "food", ignore = true)
	@Mapping(target = "created", ignore = true)
	@Mapping(target = "createdBy", ignore = true)
	@Mapping(target = "updated", ignore = true)
	@Mapping(target = "updatedBy", ignore = true)
	FoodNutritionProfile toEntity(FoodNutritionProfileDTO dto);

	@Mapping(target = "foodOid", source = "id.foodOid")
	@Mapping(target = "prepState", source = "id.prepState")
	@Mapping(target = "unitConversions", ignore = true)
	FoodNutritionProfileDTO toDto(FoodNutritionProfile entity);
}
