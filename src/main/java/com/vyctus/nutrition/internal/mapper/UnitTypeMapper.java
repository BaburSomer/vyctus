package com.vyctus.nutrition.internal.mapper;

import org.mapstruct.Mapper;

import com.vyctus.nutrition.api.model.UnitTypeDTO;
import com.vyctus.nutrition.internal.entity.UnitType;

@Mapper(componentModel = "spring")
public interface UnitTypeMapper {

	UnitType toEntity(UnitTypeDTO dto);

	UnitTypeDTO toDto(UnitType entity);

}
