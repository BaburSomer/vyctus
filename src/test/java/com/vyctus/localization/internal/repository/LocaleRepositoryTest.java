/**
 * @Autor: 	 Babür Somer
 * @Date:	 11.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.localization.internal.entity.Locale;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class LocaleRepositoryTest {

	@Autowired
	private LocaleRepository repo;

	private Locale locale;

	@BeforeEach
	void setUp() throws Exception {
		this.locale = Locale.builder()
				.localeId("fr")
				.name("French")
				.description("Français")
				.fallbackLocaleId("tr")
				.active(true)
				.build();
	}

	@Test
	void shouldFindSeededLocaleById() {
		Optional<Locale> read = repo.findById("tr");

		assertThat(read).isPresent();

		Locale found = read.orElseThrow();
		assertThat(found.getName()).isEqualTo("Turkish");
		assertThat(found.getDescription()).isEqualTo("Türkçe");
		assertThat(found.getFallbackLocaleId()).isNull();
		assertThat(found.isActive()).isTrue();
	}

	@Test
	void shouldReturnEmptyWhenLocaleDoesNotExist() {
		Optional<Locale> read = repo.findById("xx");

		assertThat(read).isEmpty();
	}

	@Test
	void shouldListAllSeededLocales() {
		List<Locale> locales = repo.findAll();

		assertThat(locales).extracting(Locale::getLocaleId).containsExactlyInAnyOrder("en", "tr", "de");
	}

	@Test
	void shouldSaveAndFindLocaleWithFallbackLocale() {
		repo.saveAndFlush(this.locale);

		Locale found = repo.findById("fr").orElseThrow();

		assertThat(found.getName()).isEqualTo("French");
		assertThat(found.getDescription()).isEqualTo("Français");
		assertThat(found.getFallbackLocaleId()).isEqualTo("tr");
		assertThat(found.isActive()).isTrue();
	}

	@Test
	void shouldRejectUnknownFallbackLocale() {
		this.locale.setFallbackLocaleId("xx");

		assertThatThrownBy(() -> repo.saveAndFlush(this.locale)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRetrieveActiveLocalesOnly() {
		this.locale.setActive(false);
		repo.saveAndFlush(this.locale);

		List<Locale> activeLocales = repo.listAllActiveLocales();

		assertThat(activeLocales).extracting(Locale::getLocaleId).containsExactlyInAnyOrder("en", "tr", "de");
	}
}
