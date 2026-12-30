package com.vyctus.diary.api.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class MealDTO {

	private UUID                oid;
	private UUID                userOid;
	private String              mealType;
	private Date                mealDate;
	private Time                mealTime;
	private BigDecimal          totalCalories;
	@ToString.Exclude
	private String              notes;
	@Builder.Default
	private List<MealItemDTO>   mealItems = new ArrayList<>();

	/* Audit fields */
	private Integer version;

	/** Lombok adds the rest; its own toString would print the personal data (#75). */
	public static class MealDTOBuilder {

		@Override
		public String toString() {
			return "MealDTO.MealDTOBuilder";
		}
	}
}
