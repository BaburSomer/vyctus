package com.vyctus.nutrition.api.service;

import java.util.List;
import java.util.Optional;

import com.vyctus.nutrition.api.model.UnitDTO;
import com.vyctus.nutrition.api.model.UnitTypeDTO;

/**
 * Read-only access to unit types and units (reference data loaded by Flyway).
 */
public interface UnitService {

	List<UnitTypeDTO> listUnitTypes();

	List<UnitDTO> listUnits();

	List<UnitDTO> retrieveUnitsForUnitType(String unitType);

	Optional<UnitDTO> findUnitByName(String name);

	/** true when the unit exists and is enabled. */
	boolean isValidUnit(String name);
}
