/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.api.service.impl;

import java.util.List;
import java.util.Optional;

import com.vyctus.localization.api.model.LocaleDTO;
import com.vyctus.localization.api.service.LocaleService;

public class LocaleServiceImpl implements LocaleService {

	@Override
	public List<LocaleDTO> listLocales() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Optional<LocaleDTO> findLocaleById(String localeId) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<LocaleDTO> listActiveLocales() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public boolean isValidLocale(String localeId) {
		// TODO Auto-generated method stub
		return false;
	}
}
