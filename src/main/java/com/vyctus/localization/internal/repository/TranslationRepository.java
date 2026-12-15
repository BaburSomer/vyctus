/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.internal.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.localization.internal.entity.Translation;
import com.vyctus.localization.internal.entity.TranslationId;

public interface TranslationRepository extends JpaRepository<Translation, TranslationId> {

	@Query("SELECT t FROM Translation t WHERE t.id.localeId = :localeId")
	List<Translation> retrieveTranslationsForLocale(String localeId);

	@Query("SELECT t FROM Translation t WHERE t.id.key = :key")
	List<Translation> retrieveTranslationsForKey(String key);
}
