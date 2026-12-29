/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.localization.internal.entity.Locale;
import com.vyctus.localization.internal.entity.Translation;
import com.vyctus.localization.internal.entity.TranslationId;

import jakarta.validation.ConstraintViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class TranslationRepositoryTest {

	@Autowired
	private TranslationRepository repo;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void shouldFindTranslationByKeyAndLocale() {
		Locale locale = new Locale();
		locale.setLocaleId("tr");

		Translation translation = new Translation();
		translation.setId(new TranslationId("FOOD_CATEGORY_FRUITS", "tr"));
		translation.setLocale(locale);
		translation.setTranslation("Meyvalar");

		entityManager.persist(translation);
		entityManager.flush();
		entityManager.clear();

		Optional<Translation> result = repo.findById(new TranslationId("FOOD_CATEGORY_FRUITS", "tr"));

		assertThat(result).isPresent();
		assertThat(result.get().getTranslation()).isEqualTo("Meyvalar");
	}

	@Test
	void shouldReturnEmptyWhenTranslationDoesNotExist() {
		Optional<Translation> result = repo.findById(new TranslationId("UNKNOWN_KEY", "en"));

		assertThat(result).isEmpty();
	}

	@Test
	void shouldFindSeededTranslation() {
		Optional<Translation> result = repo.findById(new TranslationId("BREAKFAST", "tr"));

		assertThat(result).isPresent();
		assertThat(result.get().getTranslation()).isEqualTo("Kahvaltı");
	}

	@Test
	void shouldLoadLocaleOfTranslation() {
		Translation found = repo.findById(new TranslationId("BREAKFAST", "tr")).orElseThrow();

		assertThat(found.getLocale().getLocaleId()).isEqualTo("tr");
		assertThat(found.getLocale().getName()).isEqualTo("Turkish");
	}

	@Test
	void shouldRejectTranslationForUnknownLocale() {
		Locale unknown = new Locale();
		unknown.setLocaleId("xx");

		Translation translation = new Translation();
		translation.setId(new TranslationId("BREAKFAST", "xx"));
		translation.setLocale(unknown);
		translation.setTranslation("Unknown");

		assertThatThrownBy(() -> repo.saveAndFlush(translation)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRetrieveTranslationsForLocale() {
		List<Translation> translations = repo.retrieveTranslationsForLocale("de");

		assertThat(translations).hasSize(82);
		assertThat(translations).extracting(t -> t.getId().getLocaleId()).containsOnly("de");
	}

	@Test
	void shouldRetrieveTranslationsForKey() {
		List<Translation> translations = repo.retrieveTranslationsForKey("BREAKFAST");

		assertThat(translations).extracting(t -> t.getId().getLocaleId()).containsExactlyInAnyOrder("en", "tr", "de");
		assertThat(translations).extracting(Translation::getTranslation).containsExactlyInAnyOrder("Breakfast", "Kahvaltı", "Frühstück");
	}

	@ParameterizedTest
	@ValueSource(strings = { "second breakfast", "Breakfast", "TOO_LONG_KEY_WITH_MORE_THAN_FIFTY_CHARACTERS_IN_TOTAL" })
	void shouldRejectTranslationKeyThatBreaksTheKeyRule(String key) {
		Translation translation = new Translation();
		translation.setId(new TranslationId(key, "en"));
		translation.setLocale(entityManager.find(Locale.class, "en"));
		translation.setTranslation("Test");

		assertThatThrownBy(() -> entityManager.persistAndFlush(translation))
				.isInstanceOf(ConstraintViolationException.class);
	}
}
