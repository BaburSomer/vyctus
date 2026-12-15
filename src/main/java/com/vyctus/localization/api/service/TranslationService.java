/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.api.service;

import java.util.List;
import java.util.Optional;

import com.vyctus.localization.api.model.TranslationDTO;

public interface TranslationService {

	List<TranslationDTO> listTranslations();

	Optional<TranslationDTO> findTranslation(String key, String localeId);

	List<TranslationDTO> retrieveTranslationsForLocale(String localeId);

	List<TranslationDTO> retrieveTranslationsForKey(String key);
}
