/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.nutrition.api.model.UnitDTO;
import com.vyctus.nutrition.internal.entity.Unit;

class UnitMapperTest {

	private UnitMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(UnitMapper.class);
	}

	@Test
	void shouldMapUnitWithTypeAndBaseFactorToDto() {
		Unit entity = Unit.builder().name("TABLESPOON").description("DESCR_TABLESPOON").unitType("VOLUME")
				.toBaseFactor(new BigDecimal("15.000000")).enabled(true).build();

		UnitDTO dto = mapper.toDto(entity);

		assertThat(dto.getName()).isEqualTo("TABLESPOON");
		assertThat(dto.getDescription()).isEqualTo("DESCR_TABLESPOON");
		assertThat(dto.getUnitType()).isEqualTo("VOLUME");
		assertThat(dto.getToBaseFactor()).isEqualByComparingTo("15");
		assertThat(dto.isEnabled()).isTrue();
	}

	@Test
	void shouldMapDtoToUnitWithoutBaseFactor() {
		UnitDTO dto = UnitDTO.builder().name("PIECE").description("DESCR_PIECE").unitType("COUNT").enabled(true).build();

		Unit entity = mapper.toEntity(dto);

		assertThat(entity.getName()).isEqualTo("PIECE");
		assertThat(entity.getDescription()).isEqualTo("DESCR_PIECE");
		assertThat(entity.getUnitType()).isEqualTo("COUNT");
		assertThat(entity.getToBaseFactor()).isNull();
		assertThat(entity.isEnabled()).isTrue();
	}

	@Test
	void shouldReturnNullWhenUnitIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
