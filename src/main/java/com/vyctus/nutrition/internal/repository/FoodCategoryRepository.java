package com.vyctus.nutrition.internal.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vyctus.nutrition.internal.entity.FoodCategory;

public interface FoodCategoryRepository extends JpaRepository<FoodCategory, String> {
}
