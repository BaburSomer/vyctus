/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.api.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.localization.api.model.TranslationDTO;
import com.vyctus.localization.api.service.TranslationService;
import com.vyctus.localization.internal.entity.TranslationId;
import com.vyctus.localization.internal.mapper.TranslationMapper;
import com.vyctus.localization.internal.repository.LocaleRepository;
import com.vyctus.localization.internal.repository.TranslationRepository;

@Service
@Transactional(readOnly = true)
public class TranslationServiceImpl implements TranslationService {

	private final TranslationRepository repo;
	private final LocaleRepository      localeRepo;
	private final TranslationMapper     mapper;

	public TranslationServiceImpl(TranslationRepository repo, LocaleRepository localeRepo, TranslationMapper mapper) {
		super();
		this.repo       = repo;
		this.localeRepo = localeRepo;
		this.mapper     = mapper;
	}

	@Override
	public List<TranslationDTO> listTranslations() {
		return repo.findAll().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<TranslationDTO> findTranslation(String key, String localeId) {
		Optional<TranslationDTO> translation = repo.findById(new TranslationId(key, localeId)).map(mapper::toDto);

		if (translation.isPresent()) {
			return translation;
		}

		/* One-level fallback to the fallback locale of the requested locale */
		return localeRepo.findById(localeId)
				.map(locale -> locale.getFallbackLocaleId())
				.flatMap(fallbackLocaleId -> repo.findById(new TranslationId(key, fallbackLocaleId)))
				.map(mapper::toDto);
	}

	@Override
	public List<TranslationDTO> retrieveTranslationsForLocale(String localeId) {
		return repo.retrieveTranslationsForLocale(localeId).stream().map(mapper::toDto).toList();
	}

	@Override
	public List<TranslationDTO> retrieveTranslationsForKey(String key) {
		return repo.retrieveTranslationsForKey(key).stream().map(mapper::toDto).toList();
	}
}
