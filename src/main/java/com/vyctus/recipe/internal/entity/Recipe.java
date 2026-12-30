/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.entity;

import com.vyctus.common.audit.AuditFieldsListener;
import com.vyctus.common.audit.Auditable;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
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

/**
 * A recipe with its ingredients (aggregate root).
 */
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
@Getter
@Setter
@Entity
@EntityListeners(AuditFieldsListener.class)
@Table(name = "recipes", schema = "recipe")
public class Recipe implements Auditable {

	public static final String I18N_KEY_PATTERN = "^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$";

	@Id
	@GeneratedValue(generator = "UUID")
	@UuidGenerator
	@Column(name = "oid", updatable = false, nullable = false)
	private UUID oid;

	@NotBlank
	@Size(max = 100)
	/** Unique in any spelling, see the index of V39. */
	@Column(name = "name", length = 100, nullable = false)
	private String name;

	@Column(name = "description")
	private String description;

	@Column(name = "instructions")
	private String instructions;

	@NotNull
	@Min(1)
	@Column(name = "servings", nullable = false)
	private Integer servings;

	/** Amount of the finished dish; null together with the unit when it is not known. */
	@DecimalMin("0.01")
	@Column(name = "yield_amount", precision = 7, scale = 2)
	private BigDecimal yieldAmount;

	/** Name of a nutrition unit, without a foreign key. */
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "yield_unit", length = 50)
	private String yieldUnit;

	@Size(max = 255)
	@Column(name = "recipe_source", length = 255)
	private String recipeSource;

	@Builder.Default
	@Column(name = "enabled", nullable = false)
	private boolean enabled = true;

	@Valid
	@ToString.Exclude
	@Builder.Default
	@OrderBy("position")
	@OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<RecipeIngredient> ingredients = new ArrayList<>();

	/* Audit fields */
	@Version
	private Integer version;

	@CreationTimestamp
	private Timestamp created;

	@NotNull
	@NotBlank
	@Size(max = 50)
	@Column(length = 50)
	private String createdBy;

	@UpdateTimestamp
	private Timestamp updated;

	@Size(max = 50)
	@Column(length = 50)
	private String updatedBy;

	public void addIngredient(RecipeIngredient ingredient) {
		ingredient.setRecipe(this);
		ingredients.add(ingredient);
	}

	public void removeIngredient(RecipeIngredient ingredient) {
		ingredients.remove(ingredient);
		ingredient.setRecipe(null);
	}

	/** The database sorts only when it loads: restores the order after the positions have changed. */
	public void sortIngredients() {
		ingredients.sort(Comparator.comparing(RecipeIngredient::getPosition));
	}
}
