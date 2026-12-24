package com.vyctus.nutrition.internal.entity;

import static com.vyctus.nutrition.internal.entity.UnitType.I18N_KEY_PATTERN;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Unit of an amount (GRAM, TABLESPOON, PIECE ...). Name and description are i18n keys.
 * toBaseFactor is the amount of the base unit of the unit type (GRAM, MILLILITER) in one unit;
 * it is null for COUNT and SERVING units, which need a food-specific conversion.
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "units", schema = "nutrition")
public class Unit {

	@Id
	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "name", length = 50, nullable = false, unique = true, updatable = false)
	private String name;

	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "description", length = 50)
	private String description;

	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "unit_type", length = 50, nullable = false)
	private String unitType;

	@DecimalMin(value = "0", inclusive = false)
	@Column(name = "to_base_factor", precision = 12, scale = 6)
	private BigDecimal toBaseFactor;

	@Column(name = "enabled", nullable = false)
	private boolean enabled;
}
