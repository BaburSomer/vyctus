/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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
import com.vyctus.nutrition.api.exception.InvalidPreparationStateException;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.exception.MissingNutritionProfileException;
import com.vyctus.nutrition.api.exception.UnconvertibleUnitException;
import com.vyctus.nutrition.api.exception.UnknownFoodException;
import com.vyctus.nutrition.api.model.NutritionValuesDTO;
import com.vyctus.nutrition.api.service.FoodService;
import com.vyctus.nutrition.api.service.NutritionCalculationService;
import com.vyctus.nutrition.api.service.PreparationStateService;
import com.vyctus.nutrition.api.service.UnitService;
import com.vyctus.recipe.api.exception.UnknownRecipeException;
import com.vyctus.recipe.api.service.RecipeService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class MealServiceImpl implements MealService {

	private static final ValueRange AMOUNT   = ValueRange.between("0.01", "9999.99");
	private static final ValueRange CALORIES = ValueRange.between("0", "9999.99");

	private static final int UNIT_MAX_LENGTH = 50;

	private final MealRepository              repo;
	private final MealMapper                  mapper;
	private final MealItemMapper              itemMapper;
	private final UserService                 userService;
	private final MealTypeService             mealTypeService;
	private final FoodService                 foodService;
	private final PreparationStateService     preparationStateService;
	private final UnitService                 unitService;
	private final RecipeService               recipeService;
	private final NutritionCalculationService calculationService;

	public MealServiceImpl(MealRepository repo, MealMapper mapper, MealItemMapper itemMapper, UserService userService,
			MealTypeService mealTypeService, FoodService foodService, PreparationStateService preparationStateService,
			UnitService unitService, RecipeService recipeService, NutritionCalculationService calculationService) {
		super();
		this.repo                    = repo;
		this.mapper                  = mapper;
		this.itemMapper              = itemMapper;
		this.userService             = userService;
		this.mealTypeService         = mealTypeService;
		this.foodService             = foodService;
		this.preparationStateService = preparationStateService;
		this.unitService             = unitService;
		this.recipeService           = recipeService;
		this.calculationService      = calculationService;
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
		List<WrittenItem> items = checkAndCalculate(IntStream.range(0, dto.getMealItems().size())
				.mapToObj(i -> new WrittenItem(i, dto.getMealItems().get(i), null)).toList());

		Meal meal = mapper.toEntity(dto.toBuilder().mealItems(items.stream().map(item -> item.dto).toList()).build());
		// An insert always creates new rows: the database identity of the DTO is ignored, also in the items.
		meal.setOid(null);
		meal.setVersion(null);
		meal.getMealItems().forEach(MealServiceImpl::resetIdentity);
		meal.setTotalCalories(sumCalories(items));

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
			if (changes.written.isEmpty()) {
				log.warn("Meal {} is not updated: a meal must have at least one item", meal.getOid());
				return mapper.toDto(meal);
			}
			List<WrittenItem> items = checkAndCalculate(changes.written);

			meal.setMealType(dto.getMealType());
			meal.setMealDate(dto.getMealDate());
			meal.setMealTime(dto.getMealTime());
			meal.setNotes(dto.getNotes());

			meal.setTotalCalories(sumCalories(items));
			// Changes the row of the meal itself, so that its version is raised also when only items changed.
			meal.setUpdated(Timestamp.from(Instant.now()));
			// The meal goes first: a conflict must be found by its version, not by a constraint of the items.
			repo.flush();

			applyItemChanges(meal, items, changes.removed);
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
		List<WrittenItem> written = new ArrayList<>();
		List<UUID> repeatedOids = new ArrayList<>();
		List<UUID> unknownOids = new ArrayList<>();

		for (int i = 0; i < itemDtos.size(); i++) {
			MealItemDTO itemDto = itemDtos.get(i);
			UUID itemOid = itemDto.getOid();
			if (itemOid == null) {
				written.add(new WrittenItem(i, itemDto, null));
			} else if (missing.containsKey(itemOid)) {
				written.add(new WrittenItem(i, itemDto, missing.remove(itemOid)));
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
		return new ItemChanges(written, List.copyOf(missing.values()));
	}

	private void applyItemChanges(Meal meal, List<WrittenItem> items, List<MealItem> removed) {
		removed.forEach(meal::removeMealItem);
		for (WrittenItem written : items) {
			if (written.stored == null) {
				MealItem item = itemMapper.toEntity(written.dto);
				resetIdentity(item);
				meal.addMealItem(item);
			} else {
				copyValues(written.stored, written.dto);
			}
		}
	}

	/** What an update does with the items of a meal. No record: its public accessors would expose the entity. */
	private static final class ItemChanges {

		private final List<WrittenItem> written;
		private final List<MealItem>    removed;

		private ItemChanges(List<WrittenItem> written, List<MealItem> removed) {
			this.written = written;
			this.removed = removed;
		}
	}

	/** An item of the DTO that is not ignored, with its index in the list and the stored item it changes (null for a new one). */
	private static final class WrittenItem {

		private final int         index;
		private final MealItemDTO dto;
		private final MealItem    stored;

		private WrittenItem(int index, MealItemDTO dto, MealItem stored) {
			this.index  = index;
			this.dto    = dto;
			this.stored = stored;
		}

		/** true when food or recipe, preparation state and unit are the stored ones. */
		boolean keepsReferences() {
			return stored != null && Objects.equals(stored.getFoodOid(), dto.getFoodOid())
					&& Objects.equals(stored.getRecipeOid(), dto.getRecipeOid())
					&& Objects.equals(stored.getPreparationState(), dto.getPreparationState())
					&& Objects.equals(stored.getUnit(), dto.getUnit());
		}

		boolean keepsReferencesAndAmount(BigDecimal amount) {
			return keepsReferences() && stored.getAmount().compareTo(amount) == 0;
		}

		/** true when the DTO has calories that are not the stored ones. */
		boolean hasNewCalories() {
			return dto.getCalories() != null
					&& (stored == null || rounded(dto.getCalories()).compareTo(stored.getCalories()) != 0);
		}

		/** Name of a field for an error message. */
		String field(String name) {
			return "mealItems[" + index + "]." + name;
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

	private static BigDecimal sumCalories(List<WrittenItem> items) {
		return items.stream().map(item -> item.dto.getCalories()).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private static void requireItems(List<MealItemDTO> items) {
		for (int i = 0; i < items.size(); i++) {
			if (items.get(i) == null) {
				throw new InvalidValueException("mealItems[" + i + "]",
						"the item is missing, every entry of the list must be an item");
			}
		}
	}

	/** The i18n key rule; whether the unit exists is checked with the other references. */
	private static void requireUnitKey(String field, String unit) {
		if (unit == null || unit.length() > UNIT_MAX_LENGTH || !unit.matches(MealType.I18N_KEY_PATTERN)) {
			throw new InvalidValueException(field, "it must be a unit key in UPPER_SNAKE_CASE with 1 to " + UNIT_MAX_LENGTH
					+ " characters, e.g. GRAM");
		}
	}

	/**
	 * Checks the written items and their total, and returns the items with the amount as it is stored and the calculated
	 * calories. An error names the position of the item in the list of the DTO. Changes nothing, also not the DTO.
	 */
	private List<WrittenItem> checkAndCalculate(List<WrittenItem> items) {
		List<WrittenItem> calculated = new ArrayList<>();
		for (WrittenItem item : items) {
			requireOneTarget(item);
			requireUnitKey(item.field("unit"), item.dto.getUnit());
			AMOUNT.require(item.field("amount"), item.dto.getAmount());
			// Unchanged references are not checked again: a food may have been disabled since.
			if (!item.keepsReferences()) {
				requireReferences(item);
			}
			BigDecimal amount = rounded(item.dto.getAmount());
			BigDecimal calories = caloriesOf(item, amount);
			CALORIES.require(item.field("calories"), calories);
			calculated.add(new WrittenItem(item.index,
					item.dto.toBuilder().amount(amount).calories(rounded(calories)).build(), item.stored));
		}
		CALORIES.require("totalCalories", sumCalories(calculated));
		return calculated;
	}

	/**
	 * An unchanged item keeps its stored calories, so that a later change of the food or recipe does not change an old meal
	 * (decision D2 of #43). Every other item is calculated. When that is not possible, the calories of the client are used
	 * (decision D1). A client that only read them and sent them back did not give new ones: they are scaled to a new amount,
	 * and rejected for another food, recipe, state or unit.
	 */
	private BigDecimal caloriesOf(WrittenItem item, BigDecimal amount) {
		boolean givenByClient = item.hasNewCalories();
		if (!givenByClient && item.keepsReferencesAndAmount(amount)) {
			return item.stored.getCalories();
		}
		try {
			return calculate(item.dto, amount);
		} catch (MissingNutritionProfileException | UnconvertibleUnitException e) {
			if (givenByClient) {
				return item.dto.getCalories();
			}
			if (item.keepsReferences()) {
				return item.stored.getCalories().multiply(amount).divide(item.stored.getAmount(), 2, RoundingMode.HALF_UP);
			}
			throw new InvalidValueException(item.field("calories"),
					"they cannot be calculated (" + e.getMessage() + "), so the item must have new calories");
		}
	}

	private BigDecimal calculate(MealItemDTO dto, BigDecimal amount) {
		NutritionValuesDTO values = dto.getRecipeOid() != null
				? recipeService.calculateNutrition(dto.getRecipeOid(), amount, dto.getUnit())
				: calculationService.calculateNutrition(dto.getFoodOid(), dto.getPreparationState(), amount, dto.getUnit());
		return values.getCalories();
	}

	/** As the columns store it. */
	private static BigDecimal rounded(BigDecimal value) {
		return value.setScale(2, RoundingMode.HALF_UP);
	}

	private static void requireOneTarget(WrittenItem item) {
		if ((item.dto.getFoodOid() == null) == (item.dto.getRecipeOid() == null)) {
			throw new InvalidValueException("mealItems[" + item.index + "]",
					"an item must have either a foodOid or a recipeOid, not both and not none");
		}
	}

	/** The references exist in nutrition and recipe, and are enabled. */
	private void requireReferences(WrittenItem item) {
		MealItemDTO dto = item.dto;
		if (dto.getRecipeOid() != null) {
			if (!recipeService.isValidRecipe(dto.getRecipeOid())) {
				throw new UnknownRecipeException(dto.getRecipeOid());
			}
			if (dto.getPreparationState() != null) {
				throw new InvalidValueException(item.field("preparationState"),
						"it must be empty for a recipe, only a food has a preparation state");
			}
		} else {
			if (!foodService.isValidFood(dto.getFoodOid())) {
				throw new UnknownFoodException(dto.getFoodOid());
			}
			if (!preparationStateService.isValidPreparationState(dto.getPreparationState())) {
				throw new InvalidPreparationStateException(dto.getPreparationState(),
						item.field("preparationState") + " must be an existing and enabled preparation state");
			}
		}
		if (!unitService.isValidUnit(dto.getUnit())) {
			throw new InvalidUnitException(dto.getUnit(), item.field("unit") + " must be an existing and enabled unit");
		}
	}
}
