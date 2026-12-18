/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.diary.api.model.MealTypeDTO;
import com.vyctus.diary.internal.entity.MealType;

class MealTypeMapperTest {

	private MealTypeMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(MealTypeMapper.class);
	}

	@Test
	void shouldMapMealTypeToDto() {
		MealType entity = MealType.builder().name("BREAKFAST").description("DESCR_BREAKFAST").build();

		MealTypeDTO dto = mapper.toDto(entity);

		assertThat(dto.getName()).isEqualTo("BREAKFAST");
		assertThat(dto.getDescription()).isEqualTo("DESCR_BREAKFAST");
	}

	@Test
	void shouldMapDtoToMealType() {
		MealTypeDTO dto = MealTypeDTO.builder().name("LUNCH").description("DESCR_LUNCH").build();

		MealType entity = mapper.toEntity(dto);

		assertThat(entity.getName()).isEqualTo("LUNCH");
		assertThat(entity.getDescription()).isEqualTo("DESCR_LUNCH");
	}

	@Test
	void shouldReturnNullWhenMealTypeIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
