package com.vyctus.localization.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.localization.api.model.LocaleDTO;
import com.vyctus.localization.internal.entity.Locale;

class LocaleMapperTest {

	private LocaleMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(LocaleMapper.class);
	}

	@Test
	void shouldMapLocaleToDto() {
		Locale entity = Locale.builder().localeId("en").name("English").description("English (UK)").fallbackLocaleId("tr")
				.active(true).build();

		LocaleDTO dto = mapper.toDto(entity);

		assertThat(dto.getLocaleId()).isEqualTo("en");
		assertThat(dto.getName()).isEqualTo("English");
		assertThat(dto.getDescription()).isEqualTo("English (UK)");
		assertThat(dto.getFallbackLocaleId()).isEqualTo("tr");
		assertThat(dto.isActive()).isTrue();
	}

	@Test
	void shouldMapLocaleToDtoWhenFallbackIsMissing() {
		Locale entity = Locale.builder().localeId("tr").name("Turkish").description("Türkçe").active(true).build();

		LocaleDTO dto = mapper.toDto(entity);

		assertThat(dto.getLocaleId()).isEqualTo("tr");
		assertThat(dto.getFallbackLocaleId()).isNull();
	}

	@Test
	void shouldMapDtoToLocale() {
		LocaleDTO dto = new LocaleDTO();
		dto.setLocaleId("de");
		dto.setName("German");
		dto.setDescription("Deutsch");
		dto.setFallbackLocaleId("tr");
		dto.setActive(true);

		Locale entity = mapper.toEntity(dto);

		assertThat(entity.getLocaleId()).isEqualTo("de");
		assertThat(entity.getName()).isEqualTo("German");
		assertThat(entity.getDescription()).isEqualTo("Deutsch");
		assertThat(entity.getFallbackLocaleId()).isEqualTo("tr");
		assertThat(entity.isActive()).isTrue();
	}

	@Test
	void shouldReturnNullWhenLocaleIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}
}
