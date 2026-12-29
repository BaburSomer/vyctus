/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.diary.internal.entity.HealthMetric;

public interface HealthMetricRepository extends JpaRepository<HealthMetric, UUID> {

	@Query("SELECT h FROM HealthMetric h WHERE h.userOid = :userOid ORDER BY h.measurementTime")
	List<HealthMetric> retrieveHealthMetricsForUser(UUID userOid);

	/**
	 * The health metric of the user whose measurement time is closest to the given time,
	 * before or after it. On a tie the earlier measurement wins.
	 */
	@Query("""
			SELECT h FROM HealthMetric h
			WHERE h.userOid = :userOid
			ORDER BY abs(extract(epoch from h.measurementTime) - extract(epoch from cast(:time as Timestamp))),
			         h.measurementTime
			LIMIT 1
			""")
	Optional<HealthMetric> retrieveClosestHealthMetricForUser(UUID userOid, Timestamp time);

	/** Deletes the health metrics of the user in one statement and returns their number. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("DELETE FROM HealthMetric h WHERE h.userOid = :userOid")
	int deleteByUserOid(UUID userOid);
}
