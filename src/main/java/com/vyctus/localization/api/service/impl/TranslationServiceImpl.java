/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.api.service.impl;

import java.util.List;
import java.util.Optional;

import com.vyctus.localization.api.model.TranslationDTO;
import com.vyctus.localization.api.service.TranslationService;

public class TranslationServiceImpl implements TranslationService {

	@Override
	public List<TranslationDTO> listTranslations() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Optional<TranslationDTO> findTranslation(String key, String localeId) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<TranslationDTO> retrieveTranslationsForLocale(String localeId) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<TranslationDTO> retrieveTranslationsForKey(String key) {
		// TODO Auto-generated method stub
		return null;
	}
}
