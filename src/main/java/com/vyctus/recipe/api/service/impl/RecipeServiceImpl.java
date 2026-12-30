/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.common.validation.ValueRange;
import com.vyctus.common.version.VersionCheck;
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
import com.vyctus.recipe.api.exception.EmptyRecipeException;
import com.vyctus.recipe.api.exception.RecipeNameAlreadyUsedException;
import com.vyctus.recipe.api.exception.UnknownRecipeException;
import com.vyctus.recipe.api.exception.UnknownRecipeIngredientException;
import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.api.service.RecipeService;
import com.vyctus.recipe.internal.entity.Recipe;
import com.vyctus.recipe.internal.entity.RecipeIngredient;
import com.vyctus.recipe.internal.mapper.RecipeIngredientMapper;
import com.vyctus.recipe.internal.mapper.RecipeMapper;
import com.vyctus.recipe.internal.repository.RecipeRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class RecipeServiceImpl implements RecipeService {

	private static final ValueRange SERVINGS = ValueRange.between("1", "999");
	private static final ValueRange AMOUNT   = ValueRange.between("0.01", "99999.99");

	private static final ValueRange EATEN_AMOUNT = ValueRange.atLeast("0");

	/** Includes the no-break space, which \s alone does not match. */
	private static final Pattern WHITE_SPACE = Pattern.compile("[\\s\\p{Z}]+");

	/** The lower case of İ outside a Turkish locale is i with a combining dot; NFC does not remove the dot. */
	private static final Pattern SECOND_DOT = Pattern.compile("([iİ])\\u0307");

	private static final int NAME_MAX_LENGTH   = 100;
	private static final int SOURCE_MAX_LENGTH = 255;

	private static final String PORTION = "PORTION";

	private final RecipeRepository            repo;
	private final RecipeMapper                mapper;
	private final RecipeIngredientMapper      ingredientMapper;
	private final FoodService                 foodService;
	private final PreparationStateService     preparationStateService;
	private final UnitService                 unitService;
	private final NutritionCalculationService calculationService;

	public RecipeServiceImpl(RecipeRepository repo, RecipeMapper mapper, RecipeIngredientMapper ingredientMapper,
			FoodService foodService, PreparationStateService preparationStateService, UnitService unitService,
			NutritionCalculationService calculationService) {
		this.repo                    = repo;
		this.mapper                  = mapper;
		this.ingredientMapper        = ingredientMapper;
		this.foodService             = foodService;
		this.preparationStateService = preparationStateService;
		this.unitService             = unitService;
		this.calculationService      = calculationService;
	}

	@Override
	public List<RecipeDTO> listRecipes() {
		return repo.listEnabledRecipes().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<RecipeDTO> findRecipeByOid(UUID oid) {
		return repo.findById(oid).map(mapper::toDto);
	}

	@Override
	public boolean isValidRecipe(UUID oid) {
		return oid != null && repo.findById(oid).map(Recipe::isEnabled).orElse(false);
	}

	@Override
	@Transactional(readOnly = true, noRollbackFor = { MissingNutritionProfileException.class,
			UnconvertibleUnitException.class })
	public NutritionValuesDTO calculateNutrition(UUID recipeOid, BigDecimal amount, String unit) {
		Recipe recipe = Optional.ofNullable(recipeOid).flatMap(repo::findById)
				.orElseThrow(() -> new UnknownRecipeException(recipeOid));
		EATEN_AMOUNT.require("amount", amount);
		boolean portions = PORTION.equals(unit);
		BigDecimal eaten = portions ? amount : convertToYieldUnit(recipe, amount, unit);
		BigDecimal whole = portions ? BigDecimal.valueOf(recipe.getServings()) : recipe.getYieldAmount();

		List<NutritionValuesDTO> values = recipe.getIngredients().stream()
				.map(ingredient -> calculationService.calculateNutrition(ingredient.getFoodOid(),
						ingredient.getPreparationState(), ingredient.getAmount(), ingredient.getUnit()))
				.toList();
		return NutritionValuesDTO.builder()
				.calories(share(values, NutritionValuesDTO::getCalories, eaten, whole))
				.proteins(share(values, NutritionValuesDTO::getProteins, eaten, whole))
				.carbs(share(values, NutritionValuesDTO::getCarbs, eaten, whole))
				.fat(share(values, NutritionValuesDTO::getFat, eaten, whole))
				.fiber(share(values, NutritionValuesDTO::getFiber, eaten, whole))
				.build();
	}

	@Override
	public RecipeDTO insert(RecipeDTO dto) {
		String name = checkName(dto.getName(), null);
		requireSource(dto.getRecipeSource());
		requireServings(dto.getServings());
		requireYield(dto.getYieldAmount(), dto.getYieldUnit(), null);
		List<RecipeIngredientDTO> ingredients = ingredientsOf(dto);
		if (ingredients.isEmpty()) {
			throw new EmptyRecipeException();
		}
		requireEntries(ingredients);
		for (int i = 0; i < ingredients.size(); i++) {
			requireAmount(i, ingredients.get(i));
			requireCalculable(i, ingredients.get(i));
		}

		Recipe recipe = mapper.toEntity(dto);
		recipe.setName(name);
		// An insert always creates new rows: the database identity of the DTO is ignored, also in the ingredients.
		recipe.setOid(null);
		recipe.setVersion(null);
		recipe.setYieldAmount(rounded(dto.getYieldAmount()));
		recipe.getIngredients().forEach(ingredient -> {
			resetIdentity(ingredient);
			ingredient.setAmount(rounded(ingredient.getAmount()));
		});

		Recipe saved = repo.saveAndFlush(recipe); // a constraint error must come before the log line
		log.info("Recipe {} inserted", saved.getOid());
		return mapper.toDto(saved);
	}

	@Override
	public Optional<RecipeDTO> update(UUID oid, RecipeDTO dto) {
		return repo.findById(oid).map(recipe -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), recipe.getVersion());
			String name = checkName(dto.getName(), oid);
			requireSource(dto.getRecipeSource());
			requireServings(dto.getServings());
			requireYield(dto.getYieldAmount(), dto.getYieldUnit(), recipe.getYieldUnit());
			requireEntries(ingredientsOf(dto));
			IngredientChanges changes = matchIngredients(recipe, ingredientsOf(dto));
			if (changes.written.isEmpty()) {
				logIgnored(oid, changes);
				log.warn("Recipe {} is not updated: a recipe must have at least one ingredient", oid);
				return mapper.toDto(recipe);
			}
			changes.written.forEach(this::requireValues);

			recipe.setName(name);
			recipe.setDescription(dto.getDescription());
			recipe.setInstructions(dto.getInstructions());
			recipe.setServings(dto.getServings());
			recipe.setYieldAmount(rounded(dto.getYieldAmount()));
			recipe.setYieldUnit(dto.getYieldUnit());
			recipe.setRecipeSource(dto.getRecipeSource());
			if (dto.getEnabled() != null) {
				recipe.setEnabled(dto.getEnabled());
			}
			// Changes the row of the recipe itself, so that its version is raised also when only ingredients changed.
			recipe.setUpdated(Timestamp.from(Instant.now()));
			// The recipe goes first: a conflict must be found by its version, not by a constraint of the ingredients.
			repo.flush();

			applyIngredientChanges(recipe, changes);
			Recipe saved = repo.saveAndFlush(recipe);
			logIgnored(oid, changes);
			log.info("Recipe {} updated", oid);
			return mapper.toDto(saved);
		});
	}

	@Override
	public Optional<RecipeDTO> patchByOid(UUID oid, RecipeDTO dto) {
		return repo.findById(oid).map(recipe -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), recipe.getVersion());
			// The checks query the database, so they come before the first change: a change would be flushed too early.
			String name = dto.getName() != null ? checkName(dto.getName(), oid) : recipe.getName();
			requireSource(dto.getRecipeSource());
			if (dto.getServings() != null) {
				requireServings(dto.getServings());
			}
			BigDecimal yieldAmount = dto.getYieldAmount() != null ? dto.getYieldAmount() : recipe.getYieldAmount();
			String     yieldUnit   = dto.getYieldUnit() != null ? dto.getYieldUnit() : recipe.getYieldUnit();
			requireYield(yieldAmount, yieldUnit, recipe.getYieldUnit());

			recipe.setName(name);
			recipe.setYieldAmount(rounded(yieldAmount));
			recipe.setYieldUnit(yieldUnit);
			if (dto.getDescription() != null) {
				recipe.setDescription(dto.getDescription());
			}
			if (dto.getInstructions() != null) {
				recipe.setInstructions(dto.getInstructions());
			}
			if (dto.getServings() != null) {
				recipe.setServings(dto.getServings());
			}
			if (dto.getRecipeSource() != null) {
				recipe.setRecipeSource(dto.getRecipeSource());
			}
			if (dto.getEnabled() != null) {
				recipe.setEnabled(dto.getEnabled());
			}

			Recipe saved = repo.saveAndFlush(recipe);
			log.info("Recipe {} patched", oid);
			return mapper.toDto(saved);
		});
	}

	@Override
	public boolean disableByOid(UUID oid) {
		Optional<Recipe> found = repo.findById(oid);
		found.filter(Recipe::isEnabled).ifPresent(recipe -> {
			recipe.setEnabled(false);
			repo.saveAndFlush(recipe);
			log.info("Recipe {} disabled", oid);
		});
		return found.isPresent();
	}

	/**
	 * Matches the ingredients by oid within this recipe only, with the rules of the meal items (decision D7 of #35).
	 * Changes nothing; see {@link #applyIngredientChanges}.
	 */
	private IngredientChanges matchIngredients(Recipe recipe, List<RecipeIngredientDTO> dtos) {
		Map<UUID, RecipeIngredient> missing = recipe.getIngredients().stream()
				.collect(Collectors.toMap(RecipeIngredient::getOid, Function.identity()));
		// The ingredients were loaded after the recipe: do not judge the DTO by ingredients of a newer version.
		if (repo.isOutdated(recipe.getOid(), recipe.getVersion())) {
			throw new ObjectOptimisticLockingFailureException(Recipe.class, recipe.getOid());
		}

		Set<UUID> matchedOids = new HashSet<>();
		List<WrittenIngredient> written = new ArrayList<>();
		List<UUID> repeatedOids = new ArrayList<>();
		List<UUID> unknownOids = new ArrayList<>();

		for (int i = 0; i < dtos.size(); i++) {
			RecipeIngredientDTO dto = dtos.get(i);
			UUID oid = dto.getOid();
			if (oid == null) {
				written.add(new WrittenIngredient(i, dto, null));
			} else if (missing.containsKey(oid)) {
				written.add(new WrittenIngredient(i, dto, missing.remove(oid)));
				matchedOids.add(oid);
			} else if (matchedOids.contains(oid)) {
				repeatedOids.add(oid);
			} else {
				unknownOids.add(oid);
			}
		}

		if (!unknownOids.isEmpty() && !missing.isEmpty()) {
			throw new UnknownRecipeIngredientException(recipe.getOid(), unknownOids);
		}
		return new IngredientChanges(written, List.copyOf(missing.values()), unknownOids, repeatedOids);
	}

	/** Comes after the last check and the flush, so that a rejected update logs nothing. */
	private static void logIgnored(UUID recipeOid, IngredientChanges changes) {
		if (!changes.unknownOids.isEmpty()) {
			log.warn("Ignored unknown ingredients in the update of recipe {}: {}", recipeOid, changes.unknownOids);
		}
		if (!changes.repeatedOids.isEmpty()) {
			log.info("Ignored repeated ingredients in the update of recipe {}: {}", recipeOid, changes.repeatedOids);
		}
	}

	private void applyIngredientChanges(Recipe recipe, IngredientChanges changes) {
		changes.removed.forEach(recipe::removeIngredient);
		int position = 0;
		for (WrittenIngredient written : changes.written) {
			RecipeIngredient ingredient = written.stored;
			if (ingredient == null) {
				ingredient = ingredientMapper.toEntity(written.dto);
				resetIdentity(ingredient);
				recipe.addIngredient(ingredient);
			} else {
				copyReferences(ingredient, written.dto);
			}
			ingredient.setAmount(rounded(written.dto.getAmount()));
			ingredient.setPosition(position++);
		}
		recipe.sortIngredients();
	}

	/** What an update does with the ingredients. No record: its public accessors would expose the entity. */
	private static final class IngredientChanges {

		private final List<WrittenIngredient> written;
		private final List<RecipeIngredient>  removed;
		private final List<UUID>              unknownOids;
		private final List<UUID>              repeatedOids;

		private IngredientChanges(List<WrittenIngredient> written, List<RecipeIngredient> removed, List<UUID> unknownOids,
				List<UUID> repeatedOids) {
			this.written      = written;
			this.removed      = removed;
			this.unknownOids  = unknownOids;
			this.repeatedOids = repeatedOids;
		}
	}

	/** An ingredient of the DTO with its index in the list, and the stored ingredient it changes (null for a new one). */
	private static final class WrittenIngredient {

		private final int                 index;
		private final RecipeIngredientDTO dto;
		private final RecipeIngredient    stored;

		private WrittenIngredient(int index, RecipeIngredientDTO dto, RecipeIngredient stored) {
			this.index  = index;
			this.dto    = dto;
			this.stored = stored;
		}

		/** true when food, preparation state and unit are the stored ones. */
		boolean keepsReferences() {
			return stored != null && stored.getFoodOid().equals(dto.getFoodOid())
					&& stored.getPreparationState().equals(dto.getPreparationState())
					&& stored.getUnit().equals(dto.getUnit());
		}
	}

	/** Unchanged references are not checked again: a food may have been disabled since. */
	private void requireValues(WrittenIngredient written) {
		requireAmount(written.index, written.dto);
		if (!written.keepsReferences()) {
			requireCalculable(written.index, written.dto);
		}
	}

	/** The normalized name; it must not belong to a recipe other than the given one (null for a new recipe). */
	private String checkName(String name, UUID recipeOid) {
		String normalized = name == null ? "" : normalizeName(name);
		if (normalized.isEmpty() || normalized.length() > NAME_MAX_LENGTH) {
			throw new InvalidValueException("name", "it must have 1 to " + NAME_MAX_LENGTH + " characters");
		}
		if (repo.retrieveOidForName(normalized).filter(oid -> !oid.equals(recipeOid)).isPresent()) {
			throw new RecipeNameAlreadyUsedException(normalized);
		}
		return normalized;
	}

	/** One space between the words, and every word starts with a capital letter; the other letters stay as typed. */
	private static String normalizeName(String name) {
		String composed = SECOND_DOT.matcher(Normalizer.normalize(name, Normalizer.Form.NFC)).replaceAll("$1");
		return WHITE_SPACE.splitAsStream(composed).filter(word -> !word.isEmpty())
				.map(RecipeServiceImpl::capitalize).collect(Collectors.joining(" "));
	}

	/** i becomes İ as in Turkish, because the name does not tell its language (decision D8 of #35). */
	private static String capitalize(String word) {
		int start = 0;
		while (start < word.length() && !Character.isLetterOrDigit(word.codePointAt(start))) {
			start += Character.charCount(word.codePointAt(start)); // e.g. an opening bracket
		}
		if (start == word.length()) {
			return word;
		}
		int first = word.codePointAt(start);
		int capital = first == 'i' ? 'İ' : Character.toTitleCase(first);
		return word.substring(0, start) + Character.toString(capital) + word.substring(start + Character.charCount(first));
	}

	/** The stored unit is not checked again: it may have been disabled since. */
	private void requireYield(BigDecimal amount, String unit, String storedUnit) {
		if (amount == null && unit == null) {
			return;
		}
		if (unit == null) {
			throw new InvalidUnitException(null, "yieldUnit is missing: give yieldAmount and yieldUnit together or not at all");
		}
		if (PORTION.equals(unit)) {
			throw new InvalidUnitException(unit, "yieldUnit must not be PORTION, use servings for the number of portions");
		}
		if (!unit.equals(storedUnit) && !unitService.isValidUnit(unit)) {
			throw new InvalidUnitException(unit, "yieldUnit must be an existing and enabled unit");
		}
		AMOUNT.require("yieldAmount", amount);
	}

	private BigDecimal convertToYieldUnit(Recipe recipe, BigDecimal amount, String unit) {
		if (recipe.getYieldUnit() != null) {
			return calculationService.convert(amount, unit, recipe.getYieldUnit());
		}
		if (unit == null || unitService.findUnitByName(unit).isEmpty()) {
			throw new InvalidUnitException(unit);
		}
		throw new UnconvertibleUnitException(unit, PORTION, "the recipe has no yield, only PORTION can be used");
	}

	/** The eaten part of the sum; null when the nutrient is unknown for one ingredient (decision D3 of #43). */
	private static BigDecimal share(List<NutritionValuesDTO> values, Function<NutritionValuesDTO, BigDecimal> nutrient,
			BigDecimal eaten, BigDecimal whole) {
		BigDecimal sum = BigDecimal.ZERO;
		for (NutritionValuesDTO value : values) {
			if (nutrient.apply(value) == null) {
				return null;
			}
			sum = sum.add(nutrient.apply(value));
		}
		return sum.multiply(eaten).divide(whole, 2, RoundingMode.HALF_UP);
	}

	/** The references exist, and the nutrition values can be calculated (decision D2 of #35). */
	private void requireCalculable(int index, RecipeIngredientDTO ingredient) {
		if (!foodService.isValidFood(ingredient.getFoodOid())) {
			throw new UnknownFoodException(ingredient.getFoodOid());
		}
		if (!preparationStateService.isValidPreparationState(ingredient.getPreparationState())) {
			throw new InvalidPreparationStateException(ingredient.getPreparationState());
		}
		if (!unitService.isValidUnit(ingredient.getUnit())) {
			throw new InvalidUnitException(ingredient.getUnit(),
					"ingredients[" + index + "].unit must be an existing and enabled unit");
		}
		calculationService.calculateNutrition(ingredient.getFoodOid(), ingredient.getPreparationState(),
				ingredient.getAmount(), ingredient.getUnit());
	}

	private static List<RecipeIngredientDTO> ingredientsOf(RecipeDTO dto) {
		return dto.getIngredients() == null ? List.of() : dto.getIngredients();
	}

	private static void requireSource(String source) {
		if (source != null && source.length() > SOURCE_MAX_LENGTH) {
			throw new InvalidValueException("recipeSource", "it must have at most " + SOURCE_MAX_LENGTH + " characters");
		}
	}

	private static void requireServings(Integer servings) {
		SERVINGS.require("servings", servings == null ? null : BigDecimal.valueOf(servings));
	}

	private static void requireEntries(List<RecipeIngredientDTO> ingredients) {
		for (int i = 0; i < ingredients.size(); i++) {
			if (ingredients.get(i) == null) {
				throw new InvalidValueException("ingredients[" + i + "]",
						"the ingredient is missing, every entry of the list must be an ingredient");
			}
		}
	}

	private static void requireAmount(int index, RecipeIngredientDTO ingredient) {
		AMOUNT.require("ingredients[" + index + "].amount", ingredient.getAmount());
	}

	/** As the column stores it, so that the returned DTO carries the stored amount. */
	private static BigDecimal rounded(BigDecimal amount) {
		return amount == null ? null : amount.setScale(2, RoundingMode.HALF_UP);
	}

	private static void copyReferences(RecipeIngredient ingredient, RecipeIngredientDTO dto) {
		ingredient.setFoodOid(dto.getFoodOid());
		ingredient.setPreparationState(dto.getPreparationState());
		ingredient.setUnit(dto.getUnit());
	}

	/** A new ingredient never takes the oid or version of the DTO. */
	private static void resetIdentity(RecipeIngredient ingredient) {
		ingredient.setOid(null);
		ingredient.setVersion(null);
	}
}
