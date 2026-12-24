package com.vyctus.nutrition.api.service;

import java.util.List;
import java.util.Optional;

import com.vyctus.nutrition.api.model.PreparationStateDTO;

/**
 * Read-only access to reference data loaded by Flyway.
 */
public interface PreparationStateService {

	List<PreparationStateDTO> listPreparationStates();

	Optional<PreparationStateDTO> findPreparationStateByName(String name);

	/** true when the entry exists and is enabled. */
	boolean isValidPreparationState(String name);
}
