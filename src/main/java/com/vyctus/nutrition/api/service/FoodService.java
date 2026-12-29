package com.vyctus.nutrition.api.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.nutrition.api.model.FoodDTO;

/**
 * Food is the aggregate root of the nutrition module: its nutrition profiles and their unit conversions are
 * read and written through this service only.
 */
public interface FoodService {

	Optional<FoodDTO> findFoodByOid(UUID oid);

	/** Enabled foods of the given category, ordered by name. */
	List<FoodDTO> retrieveFoodsForCategory(String foodCategory);

	/** true when the food exists and is enabled. */
	boolean isValidFood(UUID oid);

	/**
	 * Rejects an unknown food category, preparation state or unit, a base unit of a conversion other than GRAM and
	 * MILLILITER (InvalidUnitException), a repeated preparation state (DuplicateNutritionProfileException) or conversion
	 * unit (DuplicateUnitConversionException), and missing lists, missing amounts and values out of range
	 * (InvalidValueException). An empty list is allowed. Without an enabled state the food is enabled.
	 */
	FoodDTO insert(FoodDTO food);

	/**
	 * Replaces the food, its nutrition profiles and their unit conversions. The DTO must carry the current version of the
	 * food, otherwise a StaleVersionException is thrown. The versions of the profiles and conversions are not checked:
	 * every accepted update raises the version of the food. The values are checked like in insert.
	 * Without an enabled state the stored one is kept.
	 */
	Optional<FoodDTO> update(UUID oid, FoodDTO food);

	/**
	 * Changes only the non-null fields of the food itself, also the enabled state; profiles and conversions change through update. The DTO must
	 * carry the current version, otherwise a StaleVersionException is thrown.
	 */
	Optional<FoodDTO> patchByOid(UUID oid, FoodDTO food);

	/** Foods are never deleted (decision D6 of #34); returns false when the food does not exist. */
	boolean disableByOid(UUID oid);
}
