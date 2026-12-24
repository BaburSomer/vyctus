package com.vyctus.nutrition.internal.mapper;

import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.internal.entity.Food;

@Mapper(componentModel = "spring", uses = FoodNutritionProfileMapper.class, builder = @Builder(disableBuilder = true))
public interface FoodMapper {

	@Mapping(target = "created", ignore = true)
	@Mapping(target = "createdBy", ignore = true)
	@Mapping(target = "updated", ignore = true)
	@Mapping(target = "updatedBy", ignore = true)
	Food toEntity(FoodDTO dto);

	FoodDTO toDto(Food entity);

	@AfterMapping
	default void linkNutritionProfiles(@MappingTarget Food food) {
		food.getNutritionProfiles().forEach(profile -> profile.setFood(food));
	}
}
