/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.nutrition.api.model.UnitTypeDTO;
import com.vyctus.nutrition.internal.entity.UnitType;

class UnitTypeMapperTest {

	private UnitTypeMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(UnitTypeMapper.class);
	}

	@Test
	void shouldMapUnitTypeToDto() {
		UnitType entity = UnitType.builder().name("MASS").description("DESCR_MASS").enabled(true).build();

		UnitTypeDTO dto = mapper.toDto(entity);

		assertThat(dto.getName()).isEqualTo("MASS");
		assertThat(dto.getDescription()).isEqualTo("DESCR_MASS");
		assertThat(dto.isEnabled()).isTrue();
	}

	@Test
	void shouldMapDtoToUnitType() {
		UnitTypeDTO dto = UnitTypeDTO.builder().name("VOLUME").description("DESCR_VOLUME").enabled(true).build();

		UnitType entity = mapper.toEntity(dto);

		assertThat(entity.getName()).isEqualTo("VOLUME");
		assertThat(entity.getDescription()).isEqualTo("DESCR_VOLUME");
		assertThat(entity.isEnabled()).isTrue();
	}

	@Test
	void shouldReturnNullWhenUnitTypeIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
