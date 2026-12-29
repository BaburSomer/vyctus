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

	HealthMetricDTO insert(HealthMetricDTO dto);

	/** The DTO must carry the current version, otherwise a StaleVersionException is thrown. */
	Optional<HealthMetricDTO> update(UUID oid, HealthMetricDTO dto);

	Boolean deleteByOid(UUID oid);
}
