/**
 * @Autor: 	 Babür Somer
 * @Date:	 27.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.internal.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.auth.internal.entity.UserPreference;

@Mapper(componentModel = "spring")
public interface UserPreferenceMapper {

	@Mapping(target = "created", ignore = true)
	@Mapping(target = "createdBy", ignore = true)
	@Mapping(target = "updated", ignore = true)
	@Mapping(target = "updatedBy", ignore = true)
	@Mapping(target = "user.oid", source = "userOid")
	UserPreference toEntity(UserPreferenceDTO dto);

	@Mapping(target = "userOid", source = "user.oid")
	UserPreferenceDTO toDto(UserPreference entity);

}
