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

import com.vyctus.nutrition.api.model.PreparationStateDTO;
import com.vyctus.nutrition.internal.entity.PreparationState;

class PreparationStateMapperTest {

	private PreparationStateMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(PreparationStateMapper.class);
	}

	@Test
	void shouldMapPreparationStateToDto() {
		PreparationState entity = PreparationState.builder().name("BOILED").description("DESCR_BOILED").enabled(true).build();

		PreparationStateDTO dto = mapper.toDto(entity);

		assertThat(dto.getName()).isEqualTo("BOILED");
		assertThat(dto.getDescription()).isEqualTo("DESCR_BOILED");
		assertThat(dto.isEnabled()).isTrue();
	}

	@Test
	void shouldMapDtoToPreparationState() {
		PreparationStateDTO dto = PreparationStateDTO.builder().name("BOILED").description("DESCR_BOILED").enabled(false).build();

		PreparationState entity = mapper.toEntity(dto);

		assertThat(entity.getName()).isEqualTo("BOILED");
		assertThat(entity.getDescription()).isEqualTo("DESCR_BOILED");
		assertThat(entity.isEnabled()).isFalse();
	}

	@Test
	void shouldReturnNullWhenPreparationStateIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
