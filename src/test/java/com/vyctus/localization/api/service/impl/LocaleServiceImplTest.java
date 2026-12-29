/**
 * @Autor: 	 Babür Somer
 * @Date:	 15.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vyctus.localization.api.model.LocaleDTO;
import com.vyctus.localization.internal.entity.Locale;
import com.vyctus.localization.internal.mapper.LocaleMapper;
import com.vyctus.localization.internal.repository.LocaleRepository;

@ExtendWith(MockitoExtension.class)
class LocaleServiceImplTest {

	@Mock
	private LocaleRepository repo;

	@Mock
	private LocaleMapper mapper;

	@InjectMocks
	private LocaleServiceImpl service;

	private Locale locale1;
	private Locale locale2;

	private LocaleDTO dto1;
	private LocaleDTO dto2;

	@BeforeEach
	void setUp() throws Exception {
		this.locale1 = Locale.builder().localeId("tr").name("Turkish").description("Türkçe").active(true).build();
		this.locale2 = Locale.builder().localeId("en").name("English").description("English").fallbackLocaleId("tr").active(true).build();

		this.dto1 = new LocaleDTO();
		this.dto1.setLocaleId(locale1.getLocaleId());
		this.dto1.setName(locale1.getName());
		this.dto1.setDescription(locale1.getDescription());
		this.dto1.setActive(true);

		this.dto2 = new LocaleDTO();
		this.dto2.setLocaleId(locale2.getLocaleId());
		this.dto2.setName(locale2.getName());
		this.dto2.setDescription(locale2.getDescription());
		this.dto2.setFallbackLocaleId(locale2.getFallbackLocaleId());
		this.dto2.setActive(true);
	}

	@Test
	void shouldListAllLocales() {
		when(repo.findAll()).thenReturn(List.of(locale1, locale2));
		when(mapper.toDto(locale1)).thenReturn(dto1);
		when(mapper.toDto(locale2)).thenReturn(dto2);

		List<LocaleDTO> result = service.listLocales();

		assertThat(result).extracting(LocaleDTO::getLocaleId).containsExactly("tr", "en");

		verify(repo).findAll();
	}

	@Test
	void shouldReturnEmptyListWhenNoLocalesExist() {
		when(repo.findAll()).thenReturn(List.of());

		List<LocaleDTO> result = service.listLocales();

		assertThat(result).isEmpty();

		verify(repo).findAll();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldFindLocaleById() {
		when(repo.findById("tr")).thenReturn(Optional.of(locale1));
		when(mapper.toDto(locale1)).thenReturn(dto1);

		Optional<LocaleDTO> result = service.findLocaleById("tr");

		assertThat(result).isPresent();
		assertThat(result.get().getName()).isEqualTo("Turkish");

		verify(repo).findById("tr");
	}

	@Test
	void shouldReturnEmptyWhenLocaleDoesNotExist() {
		when(repo.findById("xx")).thenReturn(Optional.empty());

		Optional<LocaleDTO> result = service.findLocaleById("xx");

		assertThat(result).isEmpty();

		verify(repo).findById("xx");
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldListActiveLocales() {
		when(repo.listAllActiveLocales()).thenReturn(List.of(locale1, locale2));
		when(mapper.toDto(locale1)).thenReturn(dto1);
		when(mapper.toDto(locale2)).thenReturn(dto2);

		List<LocaleDTO> result = service.listActiveLocales();

		assertThat(result).extracting(LocaleDTO::getLocaleId).containsExactly("tr", "en");

		verify(repo).listAllActiveLocales();
	}

	@Test
	void shouldReturnTrueWhenLocaleIsValid() {
		when(repo.findById("tr")).thenReturn(Optional.of(locale1));

		boolean result = service.isValidLocale("tr");

		assertThat(result).isTrue();

		verify(repo).findById("tr");
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldReturnFalseWhenLocaleIsInactive() {
		locale1.setActive(false);
		when(repo.findById("tr")).thenReturn(Optional.of(locale1));

		boolean result = service.isValidLocale("tr");

		assertThat(result).isFalse();

		verify(repo).findById("tr");
	}

	@Test
	void shouldReturnFalseWhenLocaleDoesNotExist() {
		when(repo.findById("xx")).thenReturn(Optional.empty());

		boolean result = service.isValidLocale("xx");

		assertThat(result).isFalse();

		verify(repo).findById("xx");
	}

	@Test
	void shouldReturnFalseWhenLocaleIdIsNullWithoutRepositoryCall() {
		assertThat(service.isValidLocale(null)).isFalse();

		verifyNoInteractions(repo);
	}
}
