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

	/**
	 * A meal without items is rejected with an EmptyMealException, an unknown or missing user with an
	 * UnknownUserException. The amount of an item must be between 0.01 and 9999.99, its calories and the total of the meal
	 * between 0 and 9999.99, and its unit must be a key in UPPER_SNAKE_CASE, otherwise an InvalidValueException is thrown.
	 *
	 * An item has either a food with a preparation state or a recipe without one, otherwise an InvalidValueException is
	 * thrown. An unknown or disabled reference is rejected with an UnknownFoodException, an UnknownRecipeException, an
	 * InvalidPreparationStateException or an InvalidUnitException.
	 *
	 * The calories of an item are calculated by nutrition or recipe from its amount, rounded to 2 decimals; those of the DTO
	 * are ignored. Only when the calculation is not possible, because a nutrition profile or a unit conversion is missing,
	 * the calories of the DTO are used; without them the MissingNutritionProfileException or UnconvertibleUnitException is
	 * thrown.
	 */
	MealDTO insert(MealDTO dto);

	/**
	 * Replaces the meal and its items. Items are matched by oid within the meal; an item without oid is added, an item
	 * of the meal that is missing in the DTO is removed. A repeated item oid is logged and ignored. Unknown item oids are
	 * logged and ignored when every item of the meal is present, otherwise the update is rejected with an
	 * UnknownMealItemException. When no item would be left, a warning is logged and the unchanged meal is returned.
	 * The DTO must carry the current version of the meal, otherwise a StaleVersionException is thrown. The versions of the
	 * items are not checked: every accepted update raises the version of the meal. Units, amounts and calories are checked like
	 * in insert, but not those of ignored items. An item that keeps its food or recipe, preparation state and unit is accepted
	 * also when one of them was disabled since.
	 *
	 * An item whose amount is the same as well keeps its stored calories, unless the DTO has other ones: then it is calculated
	 * again. When a changed item cannot be calculated, new calories of the DTO are used. Without new ones, that is none or the
	 * stored ones, the stored calories are scaled when only the amount changed; otherwise the exception of insert is thrown.
	 */
	Optional<MealDTO> update(UUID oid, MealDTO dto);

	/**
	 * Changes only the non-null fields of the meal itself; mealItems, totalCalories and userOid of the DTO are ignored.
	 * Items change through update. The DTO must carry the current version, otherwise a StaleVersionException is thrown.
	 */
	Optional<MealDTO> patchByOid(UUID oid, MealDTO dto);

	Boolean deleteByOid(UUID oid);
}
