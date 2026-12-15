package com.vyctus.localization.internal.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.vyctus.localization.api.model.TranslationDTO;
import com.vyctus.localization.internal.entity.Translation;

@Mapper(componentModel = "spring")
public interface TranslationMapper {

	@Mapping(target = "key", source = "id.key")
	@Mapping(target = "localeId", source = "id.localeId")
	TranslationDTO toDto(Translation entity);
}
