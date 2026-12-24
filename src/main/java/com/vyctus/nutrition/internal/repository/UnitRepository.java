package com.vyctus.nutrition.internal.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.nutrition.internal.entity.Unit;

public interface UnitRepository extends JpaRepository<Unit, String> {

	@Query("SELECT u FROM Unit u WHERE u.unitType = :unitType ORDER BY u.toBaseFactor NULLS LAST, u.name")
	List<Unit> retrieveUnitsForUnitType(String unitType);
}
