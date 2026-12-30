/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.entity;

import static com.vyctus.recipe.internal.entity.Recipe.I18N_KEY_PATTERN;

import com.vyctus.common.audit.AuditFieldsListener;
import com.vyctus.common.audit.Auditable;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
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

@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
@Getter
@Setter
@Entity
@EntityListeners(AuditFieldsListener.class)
@Table(name = "recipe_ingredients", schema = "recipe")
public class RecipeIngredient implements Auditable {

	@Id
	@GeneratedValue(generator = "UUID")
	@UuidGenerator
	@Column(name = "oid", updatable = false, nullable = false)
	private UUID oid;

	@ToString.Exclude
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recipe_oid", nullable = false)
	private Recipe recipe;

	/** Index in the list of ingredients. */
	@NotNull
	@Min(0)
	@Column(name = "position", nullable = false)
	private Integer position;

	/** Oid of a nutrition food, without a foreign key. */
	@NotNull
	@Column(name = "food_oid", nullable = false)
	private UUID foodOid;

	/** Name of a nutrition preparation state, without a foreign key. */
	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "preparation_state", length = 50, nullable = false)
	private String preparationState;

	/** Name of a nutrition unit, without a foreign key. */
	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "unit", length = 50, nullable = false)
	private String unit;

	@NotNull
	@DecimalMin("0.01")
	@Column(name = "amount", nullable = false, precision = 7, scale = 2)
	private BigDecimal amount;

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
}
