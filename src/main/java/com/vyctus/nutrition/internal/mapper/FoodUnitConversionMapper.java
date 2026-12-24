package com.vyctus.nutrition.internal.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.vyctus.nutrition.api.model.FoodUnitConversionDTO;
import com.vyctus.nutrition.internal.entity.FoodUnitConversion;

@Mapper(componentModel = "spring")
public interface FoodUnitConversionMapper {

	@Mapping(target = "id.foodOid", source = "foodOid")
	@Mapping(target = "id.prepState", source = "prepState")
	@Mapping(target = "id.unit", source = "unit")
	@Mapping(target = "created", ignore = true)
	@Mapping(target = "createdBy", ignore = true)
	@Mapping(target = "updated", ignore = true)
	@Mapping(target = "updatedBy", ignore = true)
	FoodUnitConversion toEntity(FoodUnitConversionDTO dto);

	@Mapping(target = "foodOid", source = "id.foodOid")
	@Mapping(target = "prepState", source = "id.prepState")
	@Mapping(target = "unit", source = "id.unit")
	FoodUnitConversionDTO toDto(FoodUnitConversion entity);

}
