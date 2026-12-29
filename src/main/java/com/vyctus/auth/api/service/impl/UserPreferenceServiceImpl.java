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
import com.vyctus.auth.api.exception.UnknownUserException;
import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.auth.api.service.UserPreferenceService;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.entity.UserPreference;
import com.vyctus.auth.internal.mapper.UserPreferenceMapper;
import com.vyctus.auth.internal.repository.UserPreferenceRepository;
import com.vyctus.auth.internal.repository.UserRepository;
import com.vyctus.common.version.VersionCheck;
import com.vyctus.localization.api.service.LocaleService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class UserPreferenceServiceImpl implements UserPreferenceService {

	private final UserPreferenceRepository repo;
	private final UserRepository           userRepo;
	private final UserPreferenceMapper     mapper;
	private final LocaleService            localeService;

	public UserPreferenceServiceImpl(UserPreferenceRepository repo, UserRepository userRepo, UserPreferenceMapper mapper,
			LocaleService localeService) {
		super();
		this.repo          = repo;
		this.userRepo      = userRepo;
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

	    User user = Optional.ofNullable(dto.getUserOid()).flatMap(userRepo::findById)
	            .orElseThrow(() -> new UnknownUserException(dto.getUserOid()));

	    UserPreference entity = mapper.toEntity(dto);
	    entity.setUser(user);
	    // An insert always creates a new row: the database identity of the DTO is ignored.
	    entity.setOid(null);
	    entity.setVersion(null);

	    UserPreference saved = repo.save(entity);
	    repo.flush(); // a constraint error must come before the log line
	    log.info("User preference {} inserted", saved.getOid());
	    return mapper.toDto(saved);
	}

	@Override
	public Optional<UserPreferenceDTO> update(UUID oid, UserPreferenceDTO dto) {
	    return repo.findById(oid)
	            .map(preference -> {
	                VersionCheck.requireCurrent(oid, dto.getVersion(), preference.getVersion());
	                preference.setTimezone(dto.getTimezone());
	                preference.setMeasurementSystem(dto.getMeasurementSystem());
	                preference.setEnergyUnit(dto.getEnergyUnit());

	                UserPreference updated = repo.save(preference);
	                repo.flush(); // raises the version before it is mapped
	                log.info("User preference {} updated", oid);

	                return mapper.toDto(updated);
	            });
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
	    if (!repo.existsById(oid)) {
	        return false;
	    }

	    repo.deleteById(oid);
	    repo.flush(); // a constraint error must come before the log line
	    log.info("User preference {} deleted", oid);
	    return true;
	}

	@Override
	public Optional<UserPreferenceDTO> patchByOid(UUID oid, UserPreferenceDTO dto) {
	    return repo.findById(oid)
	            .map(preference -> {
	                VersionCheck.requireCurrent(oid, dto.getVersion(), preference.getVersion());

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
	                repo.flush(); // raises the version before it is mapped
	                log.info("User preference {} patched", oid);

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