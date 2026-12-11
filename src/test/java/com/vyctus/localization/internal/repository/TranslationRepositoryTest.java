/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.localization.internal.entity.Locale;
import com.vyctus.localization.internal.entity.Translation;
import com.vyctus.localization.internal.entity.TranslationId;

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
}
