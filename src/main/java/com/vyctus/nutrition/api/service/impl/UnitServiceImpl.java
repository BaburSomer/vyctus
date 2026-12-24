package com.vyctus.nutrition.api.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.nutrition.api.model.UnitDTO;
import com.vyctus.nutrition.api.model.UnitTypeDTO;
import com.vyctus.nutrition.api.service.UnitService;
import com.vyctus.nutrition.internal.entity.Unit;
import com.vyctus.nutrition.internal.mapper.UnitMapper;
import com.vyctus.nutrition.internal.mapper.UnitTypeMapper;
import com.vyctus.nutrition.internal.repository.UnitRepository;
import com.vyctus.nutrition.internal.repository.UnitTypeRepository;

@Service
@Transactional(readOnly = true)
public class UnitServiceImpl implements UnitService {

	private final UnitRepository     unitRepo;
	private final UnitTypeRepository unitTypeRepo;
	private final UnitMapper         unitMapper;
	private final UnitTypeMapper     unitTypeMapper;

	public UnitServiceImpl(UnitRepository unitRepo, UnitTypeRepository unitTypeRepo, UnitMapper unitMapper,
			UnitTypeMapper unitTypeMapper) {
		this.unitRepo       = unitRepo;
		this.unitTypeRepo   = unitTypeRepo;
		this.unitMapper     = unitMapper;
		this.unitTypeMapper = unitTypeMapper;
	}

	@Override
	public List<UnitTypeDTO> listUnitTypes() {
		return unitTypeRepo.findAll().stream().map(unitTypeMapper::toDto).toList();
	}

	@Override
	public List<UnitDTO> listUnits() {
		return unitRepo.findAll().stream().map(unitMapper::toDto).toList();
	}

	@Override
	public List<UnitDTO> retrieveUnitsForUnitType(String unitType) {
		return unitRepo.retrieveUnitsForUnitType(unitType).stream().map(unitMapper::toDto).toList();
	}

	@Override
	public Optional<UnitDTO> findUnitByName(String name) {
		return unitRepo.findById(name).map(unitMapper::toDto);
	}

	@Override
	public boolean isValidUnit(String name) {
		return name != null && unitRepo.findById(name).map(Unit::isEnabled).orElse(false);
	}
}
