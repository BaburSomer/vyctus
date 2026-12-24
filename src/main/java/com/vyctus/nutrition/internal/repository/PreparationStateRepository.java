package com.vyctus.nutrition.internal.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vyctus.nutrition.internal.entity.PreparationState;

public interface PreparationStateRepository extends JpaRepository<PreparationState, String> {
}
