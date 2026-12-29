package com.vyctus.nutrition.api.service.impl;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.common.version.VersionCheck;
import com.vyctus.nutrition.api.exception.InvalidFoodCategoryException;
import com.vyctus.nutrition.api.exception.InvalidPreparationStateException;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.model.FoodUnitConversionDTO;
import com.vyctus.nutrition.api.service.FoodCategoryService;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.nutrition.api.service.PreparationStateService;
import com.vyctus.nutrition.api.service.UnitService;
import com.vyctus.nutrition.internal.entity.Food;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfileId;
import com.vyctus.nutrition.internal.entity.FoodUnitConversion;
import com.vyctus.nutrition.internal.mapper.FoodMapper;
import com.vyctus.nutrition.internal.mapper.FoodUnitConversionMapper;
import com.vyctus.nutrition.internal.repository.FoodRepository;
import com.vyctus.nutrition.internal.repository.FoodUnitConversionRepository;

@Service
@Transactional(readOnly = true)
public class FoodServiceImpl implements FoodService {

	private final FoodRepository               repo;
	private final FoodUnitConversionRepository conversionRepo;
	private final FoodMapper                   mapper;
	private final FoodUnitConversionMapper     conversionMapper;
	private final FoodCategoryService          foodCategoryService;
	private final PreparationStateService      preparationStateService;
	private final UnitService                  unitService;

	public FoodServiceImpl(FoodRepository repo, FoodUnitConversionRepository conversionRepo, FoodMapper mapper,
			FoodUnitConversionMapper conversionMapper, FoodCategoryService foodCategoryService,
			PreparationStateService preparationStateService, UnitService unitService) {
		this.repo                    = repo;
		this.conversionRepo          = conversionRepo;
		this.mapper                  = mapper;
		this.conversionMapper        = conversionMapper;
		this.foodCategoryService     = foodCategoryService;
		this.preparationStateService = preparationStateService;
		this.unitService             = unitService;
	}

	@Override
	public Optional<FoodDTO> findFoodByOid(UUID oid) {
		return repo.findById(oid).map(this::toDto);
	}

	@Override
	public List<FoodDTO> retrieveFoodsForCategory(String foodCategory) {
		return repo.retrieveFoodsForCategory(foodCategory).stream().map(this::toDto).toList();
	}

	@Override
	public boolean isValidFood(UUID oid) {
		return oid != null && repo.findById(oid).map(Food::isEnabled).orElse(false);
	}

	@Override
	@Transactional
	public FoodDTO insert(FoodDTO dto) {
		validate(dto);
		Food food = mapper.toEntity(dto);
		// An insert always creates new rows: the database identity of the DTO is ignored, also in the profiles.
		food.setOid(null);
		food.setVersion(null);
		food.getNutritionProfiles().forEach(profile -> profile.setVersion(null));

		Food saved = repo.saveAndFlush(food);
		saveConversions(saved.getOid(), dto);
		return toDto(saved);
	}

	@Override
	@Transactional
	public Optional<FoodDTO> update(UUID oid, FoodDTO dto) {
		Optional<Food> found = repo.findById(oid);
		if (found.isEmpty()) {
			return Optional.empty();
		}
		Food food = found.get();
		VersionCheck.requireCurrent(oid, dto.getVersion(), food.getVersion());
		validate(dto);

		food.setFoodCategory(dto.getFoodCategory());
		food.setName(dto.getName());
		food.setAlternateName(dto.getAlternateName());
		food.setDescription(dto.getDescription());
		food.setEnabled(dto.isEnabled());
		// Changes the row of the food itself, so that its version is raised also when only profiles or conversions changed.
		food.setUpdated(Timestamp.from(Instant.now()));
		// The food goes first: a conflict must be found by its version, not by a constraint of the profiles.
		repo.flush();

		// Conversions reference the profiles: remove them first, so that dropped profiles can be deleted.
		conversionRepo.deleteAll(conversionRepo.retrieveConversionsForFood(oid));
		conversionRepo.flush();

		mergeProfiles(food, dto.getNutritionProfiles());
		Food saved = repo.saveAndFlush(food);
		saveConversions(oid, dto);
		return Optional.of(toDto(saved));
	}

	@Override
	@Transactional
	public Optional<FoodDTO> patchByOid(UUID oid, FoodDTO dto) {
		Optional<Food> found = repo.findById(oid);
		if (found.isEmpty()) {
			return Optional.empty();
		}
		Food food = found.get();
		VersionCheck.requireCurrent(oid, dto.getVersion(), food.getVersion());
		if (dto.getFoodCategory() != null) {
			validateFoodCategory(dto.getFoodCategory());
			food.setFoodCategory(dto.getFoodCategory());
		}
		if (dto.getName() != null) {
			food.setName(dto.getName());
		}
		if (dto.getAlternateName() != null) {
			food.setAlternateName(dto.getAlternateName());
		}
		if (dto.getDescription() != null) {
			food.setDescription(dto.getDescription());
		}
		return Optional.of(toDto(repo.saveAndFlush(food)));
	}

	@Override
	@Transactional
	public boolean disableByOid(UUID oid) {
		Optional<Food> found = repo.findById(oid);
		found.ifPresent(food -> {
			food.setEnabled(false);
			repo.saveAndFlush(food);
		});
		return found.isPresent();
	}

	private void validate(FoodDTO dto) {
		validateFoodCategory(dto.getFoodCategory());
		for (FoodNutritionProfileDTO profile : dto.getNutritionProfiles()) {
			if (!preparationStateService.isValidPreparationState(profile.getPrepState())) {
				throw new InvalidPreparationStateException(profile.getPrepState());
			}
			validateUnit(profile.getRefUnit());
			profile.getUnitConversions().forEach(conversion -> validateUnit(conversion.getUnit()));
		}
	}

	private void validateFoodCategory(String foodCategory) {
		if (!foodCategoryService.isValidFoodCategory(foodCategory)) {
			throw new InvalidFoodCategoryException(foodCategory);
		}
	}

	private void validateUnit(String unit) {
		if (!unitService.isValidUnit(unit)) {
			throw new InvalidUnitException(unit);
		}
	}

	private void mergeProfiles(Food food, List<FoodNutritionProfileDTO> profiles) {
		Map<String, FoodNutritionProfileDTO> wanted = profiles.stream()
				.collect(Collectors.toMap(FoodNutritionProfileDTO::getPrepState, p -> p));

		new ArrayList<>(food.getNutritionProfiles()).stream()
				.filter(existing -> !wanted.containsKey(existing.getId().getPrepState()))
				.forEach(food::removeNutritionProfile);

		for (FoodNutritionProfileDTO dto : profiles) {
			FoodNutritionProfile profile = food.getNutritionProfiles().stream()
					.filter(existing -> existing.getId().getPrepState().equals(dto.getPrepState())).findFirst()
					.orElseGet(() -> {
						FoodNutritionProfile added = FoodNutritionProfile.builder()
								.id(new FoodNutritionProfileId(food.getOid(), dto.getPrepState())).build();
						food.addNutritionProfile(added);
						return added;
					});
			profile.setRefAmount(dto.getRefAmount());
			profile.setRefUnit(dto.getRefUnit());
			profile.setCalories(dto.getCalories());
			profile.setProteins(dto.getProteins());
			profile.setCarbs(dto.getCarbs());
			profile.setFat(dto.getFat());
			profile.setFiber(dto.getFiber());
			profile.setDataSource(dto.getDataSource());
		}
	}

	private void saveConversions(UUID foodOid, FoodDTO dto) {
		List<FoodUnitConversion> conversions = new ArrayList<>();
		for (FoodNutritionProfileDTO profile : dto.getNutritionProfiles()) {
			for (FoodUnitConversionDTO conversion : profile.getUnitConversions()) {
				conversion.setFoodOid(foodOid);
				conversion.setPrepState(profile.getPrepState());
				FoodUnitConversion entity = conversionMapper.toEntity(conversion);
				// Conversions are always written as new rows, also on update: the version of the DTO is outdated.
				entity.setVersion(null);
				conversions.add(entity);
			}
		}
		if (!conversions.isEmpty()) {
			conversionRepo.saveAll(conversions);
		}
	}

	private FoodDTO toDto(Food food) {
		FoodDTO dto = mapper.toDto(food);
		Map<String, List<FoodUnitConversionDTO>> conversions = conversionRepo.retrieveConversionsForFood(food.getOid())
				.stream().map(conversionMapper::toDto)
				.collect(Collectors.groupingBy(FoodUnitConversionDTO::getPrepState));
		dto.getNutritionProfiles()
				.forEach(profile -> profile.setUnitConversions(
						new ArrayList<>(conversions.getOrDefault(profile.getPrepState(), List.of()))));
		return dto;
	}
}
