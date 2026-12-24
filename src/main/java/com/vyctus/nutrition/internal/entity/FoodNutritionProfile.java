package com.vyctus.nutrition.internal.entity;

import static com.vyctus.nutrition.internal.entity.UnitType.I18N_KEY_PATTERN;

import java.math.BigDecimal;
import java.sql.Timestamp;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.vyctus.common.audit.AuditFieldsListener;
import com.vyctus.common.audit.Auditable;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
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

/**
 * Nutrition values of a food in one preparation state, for refAmount refUnit (e.g. 100 GRAM).
 * calories is required; proteins, carbs, fat and fiber are optional.
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@EntityListeners(AuditFieldsListener.class)
@Table(name = "food_nutrition_profiles", schema = "nutrition")
public class FoodNutritionProfile implements Auditable {

	@EmbeddedId
	private FoodNutritionProfileId id;

	@NotNull
	@DecimalMin(value = "0", inclusive = false)
	@Column(name = "reference_amount", nullable = false, precision = 6, scale = 2)
	private BigDecimal refAmount;

	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "reference_unit", length = 50, nullable = false)
	private String refUnit;

	@NotNull
	@DecimalMin("0")
	@Column(name = "calories", nullable = false, precision = 6, scale = 2)
	private BigDecimal calories;

	@DecimalMin("0")
	@Column(name = "proteins", precision = 6, scale = 2)
	private BigDecimal proteins;

	@DecimalMin("0")
	@Column(name = "carbs", precision = 6, scale = 2)
	private BigDecimal carbs;

	@DecimalMin("0")
	@Column(name = "fat", precision = 6, scale = 2)
	private BigDecimal fat;

	@DecimalMin("0")
	@Column(name = "fiber", precision = 6, scale = 2)
	private BigDecimal fiber;

	@Size(max = 1000)
	@Column(name = "data_source", length = 1000)
	private String dataSource;

	@ToString.Exclude
	@MapsId("foodOid")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "food_oid", nullable = false)
	private Food food;

	/* Audit fields */
	@Version
	private Integer version;

	@CreationTimestamp
	private Timestamp created;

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
