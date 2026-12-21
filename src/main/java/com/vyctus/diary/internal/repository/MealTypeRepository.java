/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vyctus.diary.internal.entity.MealType;

public interface MealTypeRepository extends JpaRepository<MealType, String> {
}
