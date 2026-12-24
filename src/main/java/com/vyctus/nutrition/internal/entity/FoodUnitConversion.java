package com.vyctus.nutrition.internal.entity;

import com.vyctus.common.audit.AuditFieldsListener;
import com.vyctus.common.audit.Auditable;

import java.math.BigDecimal;
import java.sql.Timestamp;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Food-specific conversion: one {@code id.unit} of the food in the given preparation state
 * is {@code amount} {@code baseUnit} (GRAM or MILLILITER). A MILLILITER -> GRAM row is the density.
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@EntityListeners(AuditFieldsListener.class)
@Table(name = "food_unit_conversions", schema = "nutrition")
public class FoodUnitConversion implements Auditable {

	@EmbeddedId
	private FoodUnitConversionId id;

	@NotNull
	@DecimalMin(value = "0", inclusive = false)
	@Column(name = "amount", nullable = false, precision = 10, scale = 3)
	private BigDecimal amount;

	@NotNull
	@Size(max = 50)
	@Column(name = "base_unit", length = 50, nullable = false)
	private String baseUnit;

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
