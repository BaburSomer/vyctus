/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.diary.api.model.MealTypeDTO;
import com.vyctus.diary.api.service.MealTypeService;
import com.vyctus.diary.internal.mapper.MealTypeMapper;
import com.vyctus.diary.internal.repository.MealTypeRepository;

@Service
@Transactional(readOnly = true)
public class MealTypeServiceImpl implements MealTypeService {

	private final MealTypeRepository repo;
	private final MealTypeMapper     mapper;

	public MealTypeServiceImpl(MealTypeRepository repo, MealTypeMapper mapper) {
		super();
		this.repo   = repo;
		this.mapper = mapper;
	}

	@Override
	public List<MealTypeDTO> listMealTypes() {
		return repo.findAll().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<MealTypeDTO> findMealTypeByName(String name) {
		return repo.findById(name).map(mapper::toDto);
	}

	@Override
	public boolean isValidMealType(String name) {
		return name != null && repo.existsById(name);
	}
}
