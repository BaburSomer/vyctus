package com.vyctus.diary.internal.mapper;

import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.internal.entity.Meal;

@Mapper(componentModel = "spring", uses = MealItemMapper.class, builder = @Builder(disableBuilder = true))
public interface MealMapper {

	@Mapping(target = "created", ignore = true)
	@Mapping(target = "createdBy", ignore = true)
	@Mapping(target = "updated", ignore = true)
	@Mapping(target = "updatedBy", ignore = true)
	Meal toEntity(MealDTO dto);

	MealDTO toDto(Meal entity);

	@AfterMapping
	default void linkMealItems(@MappingTarget Meal meal) {
		meal.getMealItems().forEach(item -> item.setMeal(meal));
	}
}