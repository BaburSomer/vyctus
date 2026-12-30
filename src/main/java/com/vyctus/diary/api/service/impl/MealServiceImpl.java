/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.service.UserService;
import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.common.validation.ValueRange;
import com.vyctus.common.version.VersionCheck;
import com.vyctus.diary.api.exception.EmptyMealException;
import com.vyctus.diary.api.exception.InvalidMealTypeException;
import com.vyctus.diary.api.exception.UnknownMealItemException;
import com.vyctus.diary.api.exception.UnknownUserException;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.diary.api.service.MealService;
import com.vyctus.diary.api.service.MealTypeService;
import com.vyctus.diary.internal.entity.Meal;
import com.vyctus.diary.internal.entity.MealItem;
import com.vyctus.diary.internal.entity.MealType;
import com.vyctus.diary.internal.mapper.MealItemMapper;
import com.vyctus.diary.internal.mapper.MealMapper;
import com.vyctus.diary.internal.repository.MealRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class MealServiceImpl implements MealService {

	private static final ValueRange AMOUNT   = ValueRange.between("0.01", "9999.99");
	private static final ValueRange CALORIES = ValueRange.between("0", "9999.99");

	private static final int UNIT_MAX_LENGTH = 50;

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
		if (Optional.ofNullable(dto.getUserOid()).flatMap(userService::findUserByOid).isEmpty()) {
			throw new UnknownUserException(dto.getUserOid());
		}
		validateMealType(dto.getMealType());
		if (itemsOf(dto).isEmpty()) {
			throw new EmptyMealException();
		}
		requireItems(dto.getMealItems());
		requireValues(dto.getMealItems(), dto.getMealItems());

		Meal meal = mapper.toEntity(dto);
		// An insert always creates new rows: the database identity of the DTO is ignored, also in the items.
		meal.setOid(null);
		meal.setVersion(null);
		meal.getMealItems().forEach(MealServiceImpl::resetIdentity);
		meal.setTotalCalories(sumCalories(dto.getMealItems()));

		Meal saved = repo.save(meal);
		repo.flush(); // a constraint error must come before the log line
		log.info("Meal {} inserted", saved.getOid());
		return mapper.toDto(saved);
	}

	@Override
	public Optional<MealDTO> update(UUID oid, MealDTO dto) {
		return repo.findById(oid).map(meal -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), meal.getVersion());
			validateMealType(dto.getMealType());
			requireItems(itemsOf(dto));
			ItemChanges changes = matchItems(meal, itemsOf(dto));
			if (changes.leaveNoItem()) {
				log.warn("Meal {} is not updated: a meal must have at least one item", meal.getOid());
				return mapper.toDto(meal);
			}
			requireValues(itemsOf(dto), changes.written());

			meal.setMealType(dto.getMealType());
			meal.setMealDate(dto.getMealDate());
			meal.setMealTime(dto.getMealTime());
			meal.setNotes(dto.getNotes());

			meal.setTotalCalories(sumCalories(changes.written()));
			// Changes the row of the meal itself, so that its version is raised also when only items changed.
			meal.setUpdated(Timestamp.from(Instant.now()));
			// The meal goes first: a conflict must be found by its version, not by a constraint of the items.
			repo.flush();

			applyItemChanges(meal, changes);
			MealDTO saved = saveAndMap(meal);
			log.info("Meal {} updated", oid);
			return saved;
		});
	}

	@Override
	public Optional<MealDTO> patchByOid(UUID oid, MealDTO dto) {
		return repo.findById(oid).map(meal -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), meal.getVersion());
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

			MealDTO saved = saveAndMap(meal);
			log.info("Meal {} patched", oid);
			return saved;
		});
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
		if (!repo.existsById(oid)) {
			return false;
		}

		repo.deleteById(oid);
		repo.flush(); // a constraint error must come before the log line
		log.info("Meal {} deleted", oid);
		return true;
	}

	/** Flushes before mapping, so that the DTO carries the raised version. */
	private MealDTO saveAndMap(Meal meal) {
		Meal saved = repo.save(meal);
		repo.flush();
		return mapper.toDto(saved);
	}

	private void validateMealType(String mealType) {
		if (!mealTypeService.isValidMealType(mealType)) {
			throw new InvalidMealTypeException(mealType);
		}
	}

	/**
	 * Items are matched by oid within this meal only: a matched item is changed in place, an item without oid is added,
	 * an item missing in the DTO is removed. Repeated oids are logged and ignored. Unknown oids are logged and ignored
	 * when no item of the meal is missing, otherwise the update is rejected (decisions D3, D6 and D7 of #69).
	 *
	 * Changes nothing; see {@link #applyItemChanges}.
	 */
	private ItemChanges matchItems(Meal meal, List<MealItemDTO> itemDtos) {
		Map<UUID, MealItem> missing = meal.getMealItems().stream()
				.collect(Collectors.toMap(MealItem::getOid, Function.identity()));
		// The items were loaded after the meal: do not judge the DTO by items of a newer version.
		if (repo.isOutdated(meal.getOid(), meal.getVersion())) {
			throw new ObjectOptimisticLockingFailureException(Meal.class, meal.getOid());
		}

		Set<UUID> matchedOids = new HashSet<>();
		Map<MealItem, MealItemDTO> changed = new LinkedHashMap<>();
		List<MealItemDTO> added = new ArrayList<>();
		List<UUID> repeatedOids = new ArrayList<>();
		List<UUID> unknownOids = new ArrayList<>();

		for (MealItemDTO itemDto : itemDtos) {
			UUID itemOid = itemDto.getOid();
			if (itemOid == null) {
				added.add(itemDto);
			} else if (missing.containsKey(itemOid)) {
				MealItem item = missing.remove(itemOid);
				changed.put(item, itemDto);
				matchedOids.add(itemOid);
			} else if (matchedOids.contains(itemOid)) {
				repeatedOids.add(itemOid);
			} else {
				unknownOids.add(itemOid);
			}
		}

		if (!unknownOids.isEmpty() && !missing.isEmpty()) {
			throw new UnknownMealItemException(meal.getOid(), unknownOids);
		}
		if (!unknownOids.isEmpty()) {
			log.warn("Ignored unknown items in the update of meal {}: {}", meal.getOid(), unknownOids);
		}
		if (!repeatedOids.isEmpty()) {
			log.info("Ignored repeated items in the update of meal {}: {}", meal.getOid(), repeatedOids);
		}
		return new ItemChanges(changed, added, List.copyOf(missing.values()));
	}

	private void applyItemChanges(Meal meal, ItemChanges changes) {
		changes.changed.forEach(MealServiceImpl::copyValues);
		changes.removed.forEach(meal::removeMealItem);
		changes.added.stream().map(itemMapper::toEntity).forEach(item -> {
			resetIdentity(item);
			meal.addMealItem(item);
		});
	}

	/** What an update does with the items of a meal. No record: its public accessors would expose the entity. */
	private static final class ItemChanges {

		private final Map<MealItem, MealItemDTO> changed;
		private final List<MealItemDTO>          added;
		private final List<MealItem>             removed;

		private ItemChanges(Map<MealItem, MealItemDTO> changed, List<MealItemDTO> added, List<MealItem> removed) {
			this.changed = changed;
			this.added   = added;
			this.removed = removed;
		}

		boolean leaveNoItem() {
			return changed.isEmpty() && added.isEmpty();
		}

		/** The items of the DTO that are written, without the ignored ones. */
		List<MealItemDTO> written() {
			return Stream.concat(changed.values().stream(), added.stream()).toList();
		}
	}

	private static List<MealItemDTO> itemsOf(MealDTO dto) {
		return dto.getMealItems() == null ? List.of() : dto.getMealItems();
	}

	private static void copyValues(MealItem item, MealItemDTO dto) {
		item.setRecipeOid(dto.getRecipeOid());
		item.setFoodOid(dto.getFoodOid());
		item.setPreparationState(dto.getPreparationState());
		item.setUnit(dto.getUnit());
		item.setAmount(dto.getAmount());
		item.setAmountSource(dto.getAmountSource());
		item.setCalories(dto.getCalories());
	}

	/** A new item never takes the oid or version of the DTO. */
	private static void resetIdentity(MealItem item) {
		item.setOid(null);
		item.setVersion(null);
	}

	private static BigDecimal sumCalories(List<MealItemDTO> items) {
		return items.stream().map(MealItemDTO::getCalories).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private static void requireItems(List<MealItemDTO> items) {
		for (int i = 0; i < items.size(); i++) {
			if (items.get(i) == null) {
				throw new InvalidValueException("mealItems[" + i + "]",
						"the item is missing, every entry of the list must be an item");
			}
		}
	}

	/** Only the i18n key rule; whether the unit exists is checked with #43. */
	private static void requireUnitKey(String field, String unit) {
		if (unit == null || unit.length() > UNIT_MAX_LENGTH || !unit.matches(MealType.I18N_KEY_PATTERN)) {
			throw new InvalidValueException(field, "it must be a unit key in UPPER_SNAKE_CASE with 1 to " + UNIT_MAX_LENGTH
					+ " characters, e.g. GRAM");
		}
	}

	/** Checks the written items and their total. An error names the position of the item in the list of the DTO. */
	private static void requireValues(List<MealItemDTO> items, List<MealItemDTO> written) {
		for (int i = 0; i < items.size(); i++) {
			MealItemDTO item = items.get(i);
			if (written.stream().anyMatch(other -> other == item)) {
				requireUnitKey("mealItems[" + i + "].unit", item.getUnit());
				AMOUNT.require("mealItems[" + i + "].amount", item.getAmount());
				CALORIES.require("mealItems[" + i + "].calories", item.getCalories());
			}
		}
		CALORIES.require("totalCalories", sumCalories(written));
	}
}
