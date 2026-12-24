package com.vyctus.nutrition.internal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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
 * Dimension of a unit (MASS, VOLUME, COUNT, SERVING). Name and description are i18n keys.
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "unit_types", schema = "nutrition")
public class UnitType {

	public static final String I18N_KEY_PATTERN = "^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$";

	@Id
	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "name", length = 50, nullable = false, updatable = false)
	private String name;

	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "description", length = 50)
	private String description;

	@Column(name = "enabled", nullable = false)
	private boolean enabled;
}
