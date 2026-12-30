package com.vyctus.diary.internal.entity;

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
@EntityListeners(AuditFieldsListener.class)
@Table(name = "meal_items", schema = "diary")
public class MealItem implements Auditable {

	@Id
	@GeneratedValue(generator = "UUID")
	@UuidGenerator
	@Column(name = "oid", length = 36, columnDefinition = "UUID", updatable = false, nullable = false)
	private UUID oid;

	@Column(name = "meal_oid", length = 36, columnDefinition = "UUID", nullable = false, insertable=false, updatable=false)
	private UUID mealOid;

	@Column(name = "recipe_oid", length = 36, columnDefinition = "UUID")
	private UUID recipeOid;

	@Column(name = "food_oid", length = 36, columnDefinition = "UUID")
	private UUID foodOid;

	/** Name of a nutrition preparation state, without a foreign key; set for a food, null for a recipe. */
	@Size(max = 50)
	@Pattern(regexp = MealType.I18N_KEY_PATTERN)
	@Column(name = "preparation_state", length = 50)
	private String preparationState;

	@NotNull
	@NotBlank
	@Size(max = 50)
	@Pattern(regexp = MealType.I18N_KEY_PATTERN)
	@Column(name = "unit", length = 50, nullable = false)
	private String unit;

	@NotNull
	@DecimalMin("0.01")
	@Column(name = "amount", precision = 6, scale = 2, nullable = false)
	private BigDecimal amount;

	@Column(name = "amount_source", length = 255)
	private String amountSource;

	@NotNull
	@DecimalMin("0")
	@Column(name = "calories", nullable = false)
	private BigDecimal calories;

	@ToString.Exclude
	/*
	* Lazy relationship. The `meal` field uses `FetchType.LAZY`. If the `toString()` method of an item is called after 
	* the session has closed (for example, in a log entry), Hibernate attempts to initialize the proxy. This throws a 
	* `LazyInitializationException`; if the session is still open, it triggers an additional query. The same applies to the
	* `mealItems` collection.
	*/
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_oid", nullable = false)
	private Meal meal;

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