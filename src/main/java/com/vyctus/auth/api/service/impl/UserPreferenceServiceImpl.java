/**
 * @Autor: 	 Babür Somer
 * @Date:	 01.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service.impl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.exception.InvalidLocaleException;
import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.auth.api.service.UserPreferenceService;
import com.vyctus.auth.internal.entity.UserPreference;
import com.vyctus.auth.internal.mapper.UserPreferenceMapper;
import com.vyctus.auth.internal.repository.UserPreferenceRepository;
import com.vyctus.localization.api.service.LocaleService;

@Service
@Transactional
public class UserPreferenceServiceImpl implements UserPreferenceService {

	private final UserPreferenceRepository repo;
	private final UserPreferenceMapper     mapper;
	private final LocaleService            localeService;

	public UserPreferenceServiceImpl(UserPreferenceRepository repo, UserPreferenceMapper mapper, LocaleService localeService) {
		super();
		this.repo          = repo;
		this.mapper        = mapper;
		this.localeService = localeService;
	}

	@Override
	public List<UserPreferenceDTO> listUserPreferences() {
	    return repo.findAll()
	            .stream()
	            .map(mapper::toDto)
	            .toList();
	}

	@Override
	public Optional<UserPreferenceDTO> findUserPreferenceByOid(UUID oid) {
	    return repo.findById(oid)
	            .map(mapper::toDto);
	}

	@Override
	public UserPreferenceDTO insert(UserPreferenceDTO dto) {
	    if (!localeService.isValidLocale(dto.getLocaleId())) {
	        throw new InvalidLocaleException(dto.getLocaleId());
	    }

	    UserPreference entity = mapper.toEntity(dto);
	    UserPreference saved = repo.save(entity);
	    return mapper.toDto(saved);
	}

	@Override
	public Optional<UserPreferenceDTO> update(UUID oid, UserPreferenceDTO dto) {
	    return repo.findById(oid)
	            .map(preference -> {
	                preference.setTimezone(dto.getTimezone());
	                preference.setMeasurementSystem(dto.getMeasurementSystem());
	                preference.setEnergyUnit(dto.getEnergyUnit());

	                UserPreference updated = repo.save(preference);

	                return mapper.toDto(updated);
	            });
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
	    if (!repo.existsById(oid)) {
	        return false;
	    }

	    repo.deleteById(oid);
	    return true;
	}

	@Override
	public Optional<UserPreferenceDTO> patchByOid(UUID oid, UserPreferenceDTO dto) {
	    return repo.findById(oid)
	            .map(preference -> {

	                if (dto.getTimezone() != null) {
	                    preference.setTimezone(dto.getTimezone());
	                }

	                if (dto.getMeasurementSystem() != null) {
	                    preference.setMeasurementSystem(dto.getMeasurementSystem());
	                }

	                if (dto.getEnergyUnit() != null) {
	                    preference.setEnergyUnit(dto.getEnergyUnit());
	                }

	                UserPreference updated = repo.save(preference);

	                return mapper.toDto(updated);
	            });	}

	@Override
	public List<UserPreferenceDTO> retrieveUserPreferencesForUser(UUID userOid) {
	    return repo.retrieveUserPreferencesForUser(userOid)
	            .stream()
	            .map(mapper::toDto)
	            .toList();
	}
}