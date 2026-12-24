package com.vyctus.nutrition.internal.entity;

import static com.vyctus.nutrition.internal.entity.UnitType.I18N_KEY_PATTERN;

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

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "preparation_states", schema = "nutrition")
public class PreparationState {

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
