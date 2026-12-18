/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.auth.api.model.UserPreferenceDTO;

public interface UserPreferenceService {

	List<UserPreferenceDTO> listUserPreferences();

	Optional<UserPreferenceDTO> findUserPreferenceByOid(UUID oid);

	UserPreferenceDTO insert(UserPreferenceDTO dto);

	Optional<UserPreferenceDTO> update(UUID oid, UserPreferenceDTO dto);

	Boolean deleteByOid(UUID oid);

	Optional<UserPreferenceDTO> patchByOid(UUID oid, UserPreferenceDTO dto);

	List<UserPreferenceDTO> retrieveUserPreferencesForUser(UUID userOid);

}