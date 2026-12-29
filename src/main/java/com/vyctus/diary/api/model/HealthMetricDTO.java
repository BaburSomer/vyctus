package com.vyctus.diary.api.model;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthMetricDTO {

	private UUID       oid;
	private UUID       userOid;
	private Timestamp  measurementTime;
	@ToString.Exclude
	private BigDecimal weight;
	@ToString.Exclude
	private BigDecimal bmi;

	/* Audit fields */
	private Integer version;

	/** Lombok adds the rest; its own toString would print the personal data (#75). */
	public static class HealthMetricDTOBuilder {

		@Override
		public String toString() {
			return "HealthMetricDTO.HealthMetricDTOBuilder";
		}
	}
}
