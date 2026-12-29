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

import com.vyctus.localization.api.model.LocaleDTO;
import com.vyctus.localization.api.service.LocaleService;
import com.vyctus.localization.internal.mapper.LocaleMapper;
import com.vyctus.localization.internal.repository.LocaleRepository;

@Service
@Transactional(readOnly = true)
public class LocaleServiceImpl implements LocaleService {

	private final LocaleRepository repo;
	private final LocaleMapper     mapper;

	public LocaleServiceImpl(LocaleRepository repo, LocaleMapper mapper) {
		super();
		this.repo   = repo;
		this.mapper = mapper;
	}

	@Override
	public List<LocaleDTO> listLocales() {
		return repo.findAll().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<LocaleDTO> findLocaleById(String localeId) {
		return repo.findById(localeId).map(mapper::toDto);
	}

	@Override
	public List<LocaleDTO> listActiveLocales() {
		return repo.listAllActiveLocales().stream().map(mapper::toDto).toList();
	}

	@Override
	public boolean isValidLocale(String localeId) {
		return localeId != null && repo.findById(localeId).map(locale -> locale.isActive()).orElse(false);
	}
}
