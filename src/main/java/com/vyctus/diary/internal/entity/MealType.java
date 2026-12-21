package com.vyctus.diary.internal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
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
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "meal_types", schema = "diary")
public class MealType {

	public static final String I18N_KEY_PATTERN = "^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$";

	@Id
	@NotNull
	@NotBlank
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "name", length = 50, updatable = false, nullable = false)
	private String name;

	@NotNull
	@NotBlank
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "description", length = 50)
	private String description;
}