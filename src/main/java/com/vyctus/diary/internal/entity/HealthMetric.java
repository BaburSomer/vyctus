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
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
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

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@EntityListeners(AuditFieldsListener.class)
@Table(name = "health_metrics", schema = "diary")

public class HealthMetric implements Auditable {

	@Id
	@GeneratedValue(generator = "UUID")
	@UuidGenerator
	@Column(name = "oid", length = 36, columnDefinition = "UUID", updatable = false, nullable = false)
	private UUID oid;

	@NotNull
	@Column(name = "user_oid", length = 36, columnDefinition = "UUID", updatable = false, nullable = false)
	private UUID userOid;

	@NotNull
	@Column(name = "measurement_time", nullable = false)
	private Timestamp measurementTime;

	@NotNull
	@DecimalMin("0.01")
	@Column(name = "weight", precision = 6, scale = 2, nullable = false)
	@ToString.Exclude
	private BigDecimal weight;

	@NotNull
	@DecimalMin("0")
	@Column(name = "bmi", precision = 6, scale = 2, nullable = false)
	@ToString.Exclude
	private BigDecimal bmi;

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

	/** Lombok adds the rest; its own toString would print the personal data (#75). */
	public static class HealthMetricBuilder {

		@Override
		public String toString() {
			return "HealthMetric.HealthMetricBuilder";
		}
	}
}
