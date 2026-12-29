/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.diary.api.model.HealthMetricDTO;

public interface HealthMetricService {

	Optional<HealthMetricDTO> findHealthMetricByOid(UUID oid);

	List<HealthMetricDTO> retrieveHealthMetricsForUser(UUID userOid);

	Optional<HealthMetricDTO> retrieveClosestHealthMetricForUser(UUID userOid, Timestamp time);

	/**
	 * Calculates the BMI from the weight and the height of the user. An unknown or missing user is rejected with an
	 * UnknownUserException, a weight outside 0.01-1000 kg or a height of the user outside 50-300 cm with an
	 * InvalidValueException.
	 */
	HealthMetricDTO insert(HealthMetricDTO dto);

	/**
	 * The DTO must carry the current version, otherwise a StaleVersionException is thrown. Weight and height are checked
	 * like in insert.
	 */
	Optional<HealthMetricDTO> update(UUID oid, HealthMetricDTO dto);

	Boolean deleteByOid(UUID oid);
}
