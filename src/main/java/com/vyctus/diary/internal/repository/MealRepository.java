/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.repository;

import java.sql.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.diary.internal.entity.Meal;

public interface MealRepository extends JpaRepository<Meal, UUID> {

	@Query("SELECT m FROM Meal m WHERE m.userOid = :userOid ORDER BY m.mealDate, m.mealTime")
	List<Meal> retrieveMealsForUser(UUID userOid);

	@Query("SELECT m FROM Meal m WHERE m.userOid = :userOid AND m.mealDate = :mealDate ORDER BY m.mealTime")
	List<Meal> retrieveMealsForUserAndDate(UUID userOid, Date mealDate);

	/** true when the meal in the database has another version or no longer exists. */
	@Query("SELECT COUNT(m) = 0 FROM Meal m WHERE m.oid = :oid AND m.version = :version")
	boolean isOutdated(UUID oid, Integer version);

	/** Deletes the meals of the user with their items, in two statements however many meals there are. Returns the number of meals. */
	default int deleteByUserOid(UUID userOid) {
		deleteItemsOfMealsByUserOid(userOid);
		return deleteMealsByUserOid(userOid);
	}

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("DELETE FROM MealItem i WHERE i.meal.oid IN (SELECT m.oid FROM Meal m WHERE m.userOid = :userOid)")
	void deleteItemsOfMealsByUserOid(UUID userOid);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("DELETE FROM Meal m WHERE m.userOid = :userOid")
	int deleteMealsByUserOid(UUID userOid);
}
