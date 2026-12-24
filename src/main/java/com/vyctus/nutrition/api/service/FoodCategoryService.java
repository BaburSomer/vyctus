package com.vyctus.nutrition.api.service;

import java.util.List;
import java.util.Optional;

import com.vyctus.nutrition.api.model.FoodCategoryDTO;

/**
 * Read-only access to reference data loaded by Flyway.
 */
public interface FoodCategoryService {

	List<FoodCategoryDTO> listFoodCategories();

	Optional<FoodCategoryDTO> findFoodCategoryByName(String name);

	/** true when the entry exists and is enabled. */
	boolean isValidFoodCategory(String name);
}
