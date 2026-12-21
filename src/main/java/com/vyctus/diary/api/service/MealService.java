/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import java.sql.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.diary.api.model.MealDTO;

/**
 * Meals are the aggregate root of the diary: meal items are created, changed and
 * deleted only together with their meal.
 */
public interface MealService {

	Optional<MealDTO> findMealByOid(UUID oid);

	List<MealDTO> retrieveMealsForUser(UUID userOid);

	List<MealDTO> retrieveMealsForUserAndDate(UUID userOid, Date mealDate);

	MealDTO insert(MealDTO dto);

	Optional<MealDTO> update(UUID oid, MealDTO dto);

	Optional<MealDTO> patchByOid(UUID oid, MealDTO dto);

	Boolean deleteByOid(UUID oid);
}
