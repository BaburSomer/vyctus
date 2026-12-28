/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.service.UserService;
import com.vyctus.diary.api.exception.InvalidMealTypeException;
import com.vyctus.diary.api.exception.UnknownUserException;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.service.MealService;
import com.vyctus.diary.api.service.MealTypeService;
import com.vyctus.diary.internal.entity.Meal;
import com.vyctus.diary.internal.entity.MealItem;
import com.vyctus.diary.internal.mapper.MealItemMapper;
import com.vyctus.diary.internal.mapper.MealMapper;
import com.vyctus.diary.internal.repository.MealRepository;

@Service
@Transactional
public class MealServiceImpl implements MealService {

	private final MealRepository  repo;
	private final MealMapper      mapper;
	private final MealItemMapper  itemMapper;
	private final UserService     userService;
	private final MealTypeService mealTypeService;

	public MealServiceImpl(MealRepository repo, MealMapper mapper, MealItemMapper itemMapper, UserService userService,
			MealTypeService mealTypeService) {
		super();
		this.repo            = repo;
		this.mapper          = mapper;
		this.itemMapper      = itemMapper;
		this.userService     = userService;
		this.mealTypeService = mealTypeService;
	}

	@Override
	public Optional<MealDTO> findMealByOid(UUID oid) {
		return repo.findById(oid).map(mapper::toDto);
	}

	@Override
	public List<MealDTO> retrieveMealsForUser(UUID userOid) {
		return repo.retrieveMealsForUser(userOid).stream().map(mapper::toDto).toList();
	}

	@Override
	public List<MealDTO> retrieveMealsForUserAndDate(UUID userOid, Date mealDate) {
		return repo.retrieveMealsForUserAndDate(userOid, mealDate).stream().map(mapper::toDto).toList();
	}

	@Override
	public MealDTO insert(MealDTO dto) {
		if (userService.findUserByOid(dto.getUserOid()).isEmpty()) {
			throw new UnknownUserException(dto.getUserOid());
		}
		validateMealType(dto.getMealType());

		Meal meal = mapper.toEntity(dto);
		// An insert always creates new rows: the database identity of the DTO is ignored, also in the items.
		meal.setOid(null);
		meal.setVersion(null);
		meal.getMealItems().forEach(item -> {
			item.setOid(null);
			item.setVersion(null);
		});
		meal.setTotalCalories(sumCalories(meal));

		return mapper.toDto(repo.save(meal));
	}

	@Override
	public Optional<MealDTO> update(UUID oid, MealDTO dto) {
		return repo.findById(oid).map(meal -> {
			validateMealType(dto.getMealType());

			meal.setMealType(dto.getMealType());
			meal.setMealDate(dto.getMealDate());
			meal.setMealTime(dto.getMealTime());
			meal.setNotes(dto.getNotes());

			new ArrayList<>(meal.getMealItems()).forEach(meal::removeMealItem);
			dto.getMealItems().stream().map(itemMapper::toEntity).forEach(meal::addMealItem);
			meal.setTotalCalories(sumCalories(meal));

			return mapper.toDto(repo.save(meal));
		});
	}

	@Override
	public Optional<MealDTO> patchByOid(UUID oid, MealDTO dto) {
		return repo.findById(oid).map(meal -> {
			if (dto.getMealType() != null) {
				validateMealType(dto.getMealType());
				meal.setMealType(dto.getMealType());
			}

			if (dto.getMealDate() != null) {
				meal.setMealDate(dto.getMealDate());
			}

			if (dto.getMealTime() != null) {
				meal.setMealTime(dto.getMealTime());
			}

			if (dto.getNotes() != null) {
				meal.setNotes(dto.getNotes());
			}

			return mapper.toDto(repo.save(meal));
		});
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
		if (!repo.existsById(oid)) {
			return false;
		}

		repo.deleteById(oid);
		return true;
	}

	private void validateMealType(String mealType) {
		if (!mealTypeService.isValidMealType(mealType)) {
			throw new InvalidMealTypeException(mealType);
		}
	}

	private static BigDecimal sumCalories(Meal meal) {
		return meal.getMealItems().stream().map(MealItem::getCalories).reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
