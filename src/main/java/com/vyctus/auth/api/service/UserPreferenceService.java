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

	Optional<UserPreferenceDTO> getUserPreferenceByOid(UUID oid);

	UserPreferenceDTO insert(UserPreferenceDTO preference);

	Optional<UserPreferenceDTO> update(UUID oid, UserPreferenceDTO preference);

	Boolean deleteById(UUID oid);

	Optional<UserPreferenceDTO> patchById(UUID oid, UserPreferenceDTO preference);

	List<UserPreferenceDTO> listUserPreferencesForUser(UUID userOid);

}