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

import com.vyctus.localization.api.model.TranslationDTO;
import com.vyctus.localization.internal.entity.Locale;
import com.vyctus.localization.internal.entity.Translation;
import com.vyctus.localization.internal.entity.TranslationId;
import com.vyctus.localization.internal.mapper.TranslationMapper;
import com.vyctus.localization.internal.repository.LocaleRepository;
import com.vyctus.localization.internal.repository.TranslationRepository;

@ExtendWith(MockitoExtension.class)
class TranslationServiceImplTest {

	@Mock
	private TranslationRepository repo;

	@Mock
	private LocaleRepository localeRepo;

	@Mock
	private TranslationMapper mapper;

	@InjectMocks
	private TranslationServiceImpl service;

	private Locale turkish;
	private Locale english;

	private Translation translationTr;
	private Translation translationEn;

	private TranslationDTO dtoTr;
	private TranslationDTO dtoEn;

	@BeforeEach
	void setUp() throws Exception {
		this.turkish = Locale.builder().localeId("tr").name("Turkish").description("Türkçe").active(true).build();
		this.english = Locale.builder().localeId("en").name("English").description("English").fallbackLocaleId("tr").active(true).build();

		this.translationTr = Translation.builder().id(new TranslationId("BREAKFAST", "tr")).locale(turkish).translation("Kahvaltı").build();
		this.translationEn = Translation.builder().id(new TranslationId("BREAKFAST", "en")).locale(english).translation("Breakfast").build();

		this.dtoTr = new TranslationDTO("BREAKFAST", "tr", "Kahvaltı");
		this.dtoEn = new TranslationDTO("BREAKFAST", "en", "Breakfast");
	}

	@Test
	void shouldListAllTranslations() {
		when(repo.findAll()).thenReturn(List.of(translationTr, translationEn));
		when(mapper.toDto(translationTr)).thenReturn(dtoTr);
		when(mapper.toDto(translationEn)).thenReturn(dtoEn);

		List<TranslationDTO> result = service.listTranslations();

		assertThat(result).extracting(TranslationDTO::getLocaleId).containsExactly("tr", "en");

		verify(repo).findAll();
	}

	@Test
	void shouldFindTranslationByKeyAndLocale() {
		when(repo.findById(new TranslationId("BREAKFAST", "tr"))).thenReturn(Optional.of(translationTr));
		when(mapper.toDto(translationTr)).thenReturn(dtoTr);

		Optional<TranslationDTO> result = service.findTranslation("BREAKFAST", "tr");

		assertThat(result).isPresent();
		assertThat(result.get().getTranslation()).isEqualTo("Kahvaltı");
	}

	@Test
	void shouldReturnEmptyWhenTranslationDoesNotExist() {
		when(repo.findById(new TranslationId("UNKNOWN_KEY", "xx"))).thenReturn(Optional.empty());
		when(localeRepo.findById("xx")).thenReturn(Optional.empty());

		Optional<TranslationDTO> result = service.findTranslation("UNKNOWN_KEY", "xx");

		assertThat(result).isEmpty();

		verify(repo).findById(new TranslationId("UNKNOWN_KEY", "xx"));
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldRetrieveTranslationsForLocale() {
		when(repo.retrieveTranslationsForLocale("tr")).thenReturn(List.of(translationTr));
		when(mapper.toDto(translationTr)).thenReturn(dtoTr);

		List<TranslationDTO> result = service.retrieveTranslationsForLocale("tr");

		assertThat(result).containsExactly(dtoTr);

		verify(repo).retrieveTranslationsForLocale("tr");
	}

	@Test
	void shouldReturnEmptyListWhenLocaleHasNoTranslations() {
		when(repo.retrieveTranslationsForLocale("de")).thenReturn(List.of());

		List<TranslationDTO> result = service.retrieveTranslationsForLocale("de");

		assertThat(result).isEmpty();

		verify(repo).retrieveTranslationsForLocale("de");
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldRetrieveTranslationsForKey() {
		when(repo.retrieveTranslationsForKey("BREAKFAST")).thenReturn(List.of(translationTr, translationEn));
		when(mapper.toDto(translationTr)).thenReturn(dtoTr);
		when(mapper.toDto(translationEn)).thenReturn(dtoEn);

		List<TranslationDTO> result = service.retrieveTranslationsForKey("BREAKFAST");

		assertThat(result).extracting(TranslationDTO::getLocaleId).containsExactlyInAnyOrder("tr", "en");

		verify(repo).retrieveTranslationsForKey("BREAKFAST");
	}

	@Test
	void shouldFallBackToFallbackLocaleWhenTranslationIsMissing() {
		when(repo.findById(new TranslationId("LUNCH", "en"))).thenReturn(Optional.empty());
		when(localeRepo.findById("en")).thenReturn(Optional.of(english));

		Translation lunchTr = Translation.builder().id(new TranslationId("LUNCH", "tr")).locale(turkish).translation("Öğle yemeği").build();
		TranslationDTO lunchTrDto = new TranslationDTO("LUNCH", "tr", "Öğle yemeği");

		when(repo.findById(new TranslationId("LUNCH", "tr"))).thenReturn(Optional.of(lunchTr));
		when(mapper.toDto(lunchTr)).thenReturn(lunchTrDto);

		Optional<TranslationDTO> result = service.findTranslation("LUNCH", "en");

		assertThat(result).isPresent();
		assertThat(result.get().getLocaleId()).isEqualTo("tr");
		assertThat(result.get().getTranslation()).isEqualTo("Öğle yemeği");

		verify(localeRepo).findById("en");
		verify(repo).findById(new TranslationId("LUNCH", "tr"));
	}

	@Test
	void shouldReturnEmptyWhenFallbackTranslationIsMissing() {
		when(repo.findById(new TranslationId("LUNCH", "en"))).thenReturn(Optional.empty());
		when(localeRepo.findById("en")).thenReturn(Optional.of(english));
		when(repo.findById(new TranslationId("LUNCH", "tr"))).thenReturn(Optional.empty());

		Optional<TranslationDTO> result = service.findTranslation("LUNCH", "en");

		assertThat(result).isEmpty();

		verify(repo).findById(new TranslationId("LUNCH", "tr"));
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldReturnEmptyWhenLocaleHasNoFallback() {
		when(repo.findById(new TranslationId("LUNCH", "tr"))).thenReturn(Optional.empty());
		when(localeRepo.findById("tr")).thenReturn(Optional.of(turkish));

		Optional<TranslationDTO> result = service.findTranslation("LUNCH", "tr");

		assertThat(result).isEmpty();

		verify(localeRepo).findById("tr");
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldNotFallBackWhenTranslationExists() {
		when(repo.findById(new TranslationId("BREAKFAST", "en"))).thenReturn(Optional.of(translationEn));
		when(mapper.toDto(translationEn)).thenReturn(dtoEn);

		Optional<TranslationDTO> result = service.findTranslation("BREAKFAST", "en");

		assertThat(result).isPresent();
		assertThat(result.get().getLocaleId()).isEqualTo("en");

		verify(repo).findById(new TranslationId("BREAKFAST", "en"));
		verifyNoInteractions(localeRepo);
	}
}
