package com.vyctus.nutrition.internal.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.nutrition.internal.entity.FoodUnitConversion;
import com.vyctus.nutrition.internal.entity.FoodUnitConversionId;

public interface FoodUnitConversionRepository extends JpaRepository<FoodUnitConversion, FoodUnitConversionId> {

	@Query("""
			SELECT c FROM FoodUnitConversion c
			WHERE c.id.foodOid = :foodOid
			ORDER BY c.id.prepState, c.id.unit""")
	List<FoodUnitConversion> retrieveConversionsForFood(UUID foodOid);

	@Query("""
			SELECT c FROM FoodUnitConversion c
			WHERE c.id.foodOid = :foodOid AND c.id.prepState = :prepState
			ORDER BY c.id.unit""")
	List<FoodUnitConversion> retrieveConversionsForFoodAndPreparationState(UUID foodOid, String prepState);
}
