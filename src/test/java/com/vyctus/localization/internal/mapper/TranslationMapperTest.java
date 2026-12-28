/**
 * @Autor: 	 Babür Somer
 * @Date:	 15.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.localization.api.model.TranslationDTO;
import com.vyctus.localization.internal.entity.Locale;
import com.vyctus.localization.internal.entity.Translation;
import com.vyctus.localization.internal.entity.TranslationId;

class TranslationMapperTest {

	private TranslationMapper mapper;

	@BeforeEach
	void setUp() throws Exception {
		this.mapper = Mappers.getMapper(TranslationMapper.class);
	}

	@Test
	void shouldMapTranslationToDto() {
		Locale locale = Locale.builder().localeId("tr").name("Turkish").description("Türkçe").active(true).build();

		Translation translation = Translation.builder()
				.id(new TranslationId("BREAKFAST", "tr"))
				.locale(locale)
				.translation("Kahvaltı")
				.build();

		TranslationDTO dto = mapper.toDto(translation);

		assertThat(dto).isNotNull();
		assertThat(dto.getKey()).isEqualTo("BREAKFAST");
		assertThat(dto.getLocaleId()).isEqualTo("tr");
		assertThat(dto.getTranslation()).isEqualTo("Kahvaltı");
	}

	@Test
	void shouldReturnNullWhenTranslationIsNull() {
		assertThat(mapper.toDto(null)).isNull();
	}

	@Test
	void shouldMapTranslationToDtoWhenIdIsNull() {
		Translation translation = Translation.builder().translation("Kahvaltı").build();

		TranslationDTO dto = mapper.toDto(translation);

		assertThat(dto.getKey()).isNull();
		assertThat(dto.getLocaleId()).isNull();
		assertThat(dto.getTranslation()).isEqualTo("Kahvaltı");
	}
}
