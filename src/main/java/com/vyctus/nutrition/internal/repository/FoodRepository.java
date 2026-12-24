package com.vyctus.nutrition.internal.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.nutrition.internal.entity.Food;

public interface FoodRepository extends JpaRepository<Food, UUID> {

	@Query("SELECT f FROM Food f WHERE f.foodCategory = :foodCategory AND f.enabled = true ORDER BY f.name")
	List<Food> retrieveFoodsForCategory(String foodCategory);
}
