/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import java.util.List;
import java.util.Optional;

import com.vyctus.diary.api.model.MealTypeDTO;

public interface MealTypeService {

	List<MealTypeDTO> listMealTypes();

	Optional<MealTypeDTO> findMealTypeByName(String name);

	boolean isValidMealType(String name);
}
