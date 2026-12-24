package com.vyctus.nutrition.api.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.nutrition.api.model.PreparationStateDTO;
import com.vyctus.nutrition.api.service.PreparationStateService;
import com.vyctus.nutrition.internal.entity.PreparationState;
import com.vyctus.nutrition.internal.mapper.PreparationStateMapper;
import com.vyctus.nutrition.internal.repository.PreparationStateRepository;

@Service
@Transactional(readOnly = true)
public class PreparationStateServiceImpl implements PreparationStateService {

	private final PreparationStateRepository repo;
	private final PreparationStateMapper     mapper;

	public PreparationStateServiceImpl(PreparationStateRepository repo, PreparationStateMapper mapper) {
		this.repo   = repo;
		this.mapper = mapper;
	}

	@Override
	public List<PreparationStateDTO> listPreparationStates() {
		return repo.findAll().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<PreparationStateDTO> findPreparationStateByName(String name) {
		return repo.findById(name).map(mapper::toDto);
	}

	@Override
	public boolean isValidPreparationState(String name) {
		return name != null && repo.findById(name).map(PreparationState::isEnabled).orElse(false);
	}
}
