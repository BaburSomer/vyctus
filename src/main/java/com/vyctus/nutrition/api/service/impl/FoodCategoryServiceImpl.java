package com.vyctus.nutrition.api.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.nutrition.api.model.FoodCategoryDTO;
import com.vyctus.nutrition.api.service.FoodCategoryService;
import com.vyctus.nutrition.internal.entity.FoodCategory;
import com.vyctus.nutrition.internal.mapper.FoodCategoryMapper;
import com.vyctus.nutrition.internal.repository.FoodCategoryRepository;

@Service
@Transactional(readOnly = true)
public class FoodCategoryServiceImpl implements FoodCategoryService {

	private final FoodCategoryRepository repo;
	private final FoodCategoryMapper     mapper;

	public FoodCategoryServiceImpl(FoodCategoryRepository repo, FoodCategoryMapper mapper) {
		this.repo   = repo;
		this.mapper = mapper;
	}

	@Override
	public List<FoodCategoryDTO> listFoodCategories() {
		return repo.findAll().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<FoodCategoryDTO> findFoodCategoryByName(String name) {
		return repo.findById(name).map(mapper::toDto);
	}

	@Override
	public boolean isValidFoodCategory(String name) {
		return name != null && repo.findById(name).map(FoodCategory::isEnabled).orElse(false);
	}
}
