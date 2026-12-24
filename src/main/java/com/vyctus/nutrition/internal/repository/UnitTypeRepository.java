package com.vyctus.nutrition.internal.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vyctus.nutrition.internal.entity.UnitType;

public interface UnitTypeRepository extends JpaRepository<UnitType, String> {
}
