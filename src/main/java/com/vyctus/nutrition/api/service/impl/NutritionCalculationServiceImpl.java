package com.vyctus.nutrition.api.service.impl;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.common.validation.ValueRange;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.exception.MissingNutritionProfileException;
import com.vyctus.nutrition.api.exception.UnconvertibleUnitException;
import com.vyctus.nutrition.api.exception.UnknownFoodException;
import com.vyctus.nutrition.api.model.NutritionValuesDTO;
import com.vyctus.nutrition.api.service.NutritionCalculationService;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;
import com.vyctus.nutrition.internal.entity.FoodUnitConversion;
import com.vyctus.nutrition.internal.entity.Unit;
import com.vyctus.nutrition.internal.repository.FoodRepository;
import com.vyctus.nutrition.internal.repository.FoodUnitConversionRepository;
import com.vyctus.nutrition.internal.repository.UnitRepository;

/**
 * The caller may catch the two exceptions of a calculation that is not possible and go on in its own transaction.
 */
@Service
@Transactional(readOnly = true, noRollbackFor = { MissingNutritionProfileException.class,
		UnconvertibleUnitException.class })
public class NutritionCalculationServiceImpl implements NutritionCalculationService {

	private static final MathContext PRECISION = MathContext.DECIMAL64;

	private static final ValueRange AMOUNT = ValueRange.atLeast("0");

	/** Base unit of each unit type whose units carry a to_base_factor. */
	private static final Map<String, String> BASE_UNITS = Map.of("MASS", "GRAM", "VOLUME", "MILLILITER");

	private final FoodRepository               foodRepo;
	private final UnitRepository               unitRepo;
	private final FoodUnitConversionRepository conversionRepo;

	public NutritionCalculationServiceImpl(FoodRepository foodRepo, UnitRepository unitRepo,
			FoodUnitConversionRepository conversionRepo) {
		this.foodRepo       = foodRepo;
		this.unitRepo       = unitRepo;
		this.conversionRepo = conversionRepo;
	}

	@Override
	public BigDecimal convert(UUID foodOid, String preparationState, BigDecimal amount, String fromUnit, String toUnit) {
		Unit from = unit(fromUnit);
		Unit to   = unit(toUnit);
		AMOUNT.require("amount", amount);
		BigDecimal generic = convertGenerically(amount, from, to);
		if (generic != null) {
			return generic;
		}

		Map<String, FoodUnitConversion> rows = conversionRepo
				.retrieveConversionsForFoodAndPreparationState(foodOid, preparationState).stream()
				.collect(Collectors.toMap(row -> row.getId().getUnit(), Function.identity()));

		Quantity source    = toBase(amount, from, rows);
		Quantity oneTarget = toBase(BigDecimal.ONE, to, rows);
		if (source == null || oneTarget == null) {
			throw new UnconvertibleUnitException(fromUnit, toUnit);
		}
		if (!source.baseUnit().equals(oneTarget.baseUnit())) {
			source = applyDensity(source, oneTarget.baseUnit(), rows);
			if (source == null) {
				throw new UnconvertibleUnitException(fromUnit, toUnit);
			}
		}
		return source.amount().divide(oneTarget.amount(), PRECISION);
	}

	@Override
	public BigDecimal convert(BigDecimal amount, String fromUnit, String toUnit) {
		Unit from = unit(fromUnit);
		Unit to   = unit(toUnit);
		AMOUNT.require("amount", amount);
		BigDecimal generic = convertGenerically(amount, from, to);
		if (generic == null) {
			throw new UnconvertibleUnitException(fromUnit, toUnit);
		}
		return generic;
	}

	@Override
	public NutritionValuesDTO calculateNutrition(UUID foodOid, String preparationState, BigDecimal amount,
			String unit) {
		FoodNutritionProfile profile = foodRepo.findById(foodOid).orElseThrow(() -> new UnknownFoodException(foodOid))
				.getNutritionProfiles().stream()
				.filter(p -> p.getId().getPrepState().equals(preparationState)).findFirst()
				.orElseThrow(() -> new MissingNutritionProfileException(foodOid, preparationState));

		BigDecimal factor = convert(foodOid, preparationState, amount, unit, profile.getRefUnit())
				.divide(profile.getRefAmount(), PRECISION);

		return NutritionValuesDTO.builder()
				.calories(scale(profile.getCalories(), factor))
				.proteins(scale(profile.getProteins(), factor))
				.carbs(scale(profile.getCarbs(), factor))
				.fat(scale(profile.getFat(), factor))
				.fiber(scale(profile.getFiber(), factor))
				.build();
	}

	private Unit unit(String name) {
		return Optional.ofNullable(name).flatMap(unitRepo::findById).orElseThrow(() -> new InvalidUnitException(name));
	}

	/** Equal units, or two units of the same type with a base factor; otherwise null. */
	private static BigDecimal convertGenerically(BigDecimal amount, Unit from, Unit to) {
		if (from.getName().equals(to.getName())) {
			return amount;
		}
		if (from.getUnitType().equals(to.getUnitType()) && from.getToBaseFactor() != null
				&& to.getToBaseFactor() != null) {
			return amount.multiply(from.getToBaseFactor()).divide(to.getToBaseFactor(), PRECISION);
		}
		return null;
	}

	/** A food-specific row wins; otherwise the generic factor of a MASS or VOLUME unit; otherwise null. */
	private static Quantity toBase(BigDecimal amount, Unit unit, Map<String, FoodUnitConversion> rows) {
		FoodUnitConversion row = rows.get(unit.getName());
		if (row != null) {
			return new Quantity(amount.multiply(row.getAmount()), row.getBaseUnit());
		}
		String baseUnit = BASE_UNITS.get(unit.getUnitType());
		if (baseUnit != null && unit.getToBaseFactor() != null) {
			return new Quantity(amount.multiply(unit.getToBaseFactor()), baseUnit);
		}
		return null;
	}

	/** MASS <-> VOLUME through the density row of the food (in either direction); null without one. */
	private static Quantity applyDensity(Quantity quantity, String targetBaseUnit,
			Map<String, FoodUnitConversion> rows) {
		FoodUnitConversion direct = rows.get(quantity.baseUnit());
		if (direct != null && direct.getBaseUnit().equals(targetBaseUnit)) {
			return new Quantity(quantity.amount().multiply(direct.getAmount()), targetBaseUnit);
		}
		FoodUnitConversion reverse = rows.get(targetBaseUnit);
		if (reverse != null && reverse.getBaseUnit().equals(quantity.baseUnit())) {
			return new Quantity(quantity.amount().divide(reverse.getAmount(), PRECISION), targetBaseUnit);
		}
		return null;
	}

	private static BigDecimal scale(BigDecimal value, BigDecimal factor) {
		return value == null ? null : value.multiply(factor).setScale(2, RoundingMode.HALF_UP);
	}

	private record Quantity(BigDecimal amount, String baseUnit) {
	}
}
