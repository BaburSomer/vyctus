/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.diary.api.model.HealthMetricDTO;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.internal.entity.HealthMetric;
import com.vyctus.diary.internal.entity.Meal;

/**
 * An entity or DTO that is logged by mistake must not write personal data into the log (#75).
 */
class PersonalDataToStringTest {

	private static final UUID       OID        = UUID.randomUUID();
	private static final Date       BIRTH_DATE = Date.valueOf("1815-12-10");
	private static final BigDecimal HEIGHT     = new BigDecimal("167.35");
	private static final BigDecimal WEIGHT     = new BigDecimal("61.85");
	private static final BigDecimal BMI        = new BigDecimal("22.09");

	private static final String[] USER_VALUES   = { "Ada", "King", "Lovelace", "Countess", "ada@example.com", "1815",
			"167.35" };
	private static final String[] METRIC_VALUES = { "61.85", "22.09" };

	@Test
	void shouldNotPrintPersonalDataOfUser() {
		User user = User.builder().oid(OID).firstName("Ada").middleName("King").lastName("Lovelace").username("Countess")
				.email("ada@example.com").birthDate(BIRTH_DATE).height(HEIGHT).build();

		assertThat(user.toString()).contains(OID.toString()).doesNotContain(USER_VALUES);
	}

	@Test
	void shouldNotPrintPersonalDataOfUserDto() {
		UserDTO dto = new UserDTO();
		dto.setOid(OID);
		dto.setFirstName("Ada");
		dto.setMiddleName("King");
		dto.setLastName("Lovelace");
		dto.setUsername("Countess");
		dto.setEmail("ada@example.com");
		dto.setBirthDate(BIRTH_DATE);
		dto.setHeight(HEIGHT);

		assertThat(dto.toString()).contains(OID.toString()).doesNotContain(USER_VALUES);
	}

	@Test
	void shouldNotPrintPersonalDataOfHealthMetric() {
		HealthMetric metric = HealthMetric.builder().oid(OID).weight(WEIGHT).bmi(BMI).build();

		assertThat(metric.toString()).contains(OID.toString()).doesNotContain(METRIC_VALUES);
	}

	@Test
	void shouldNotPrintPersonalDataOfHealthMetricDto() {
		HealthMetricDTO dto = HealthMetricDTO.builder().oid(OID).weight(WEIGHT).bmi(BMI).build();

		assertThat(dto.toString()).contains(OID.toString()).doesNotContain(METRIC_VALUES);
	}

	@Test
	void shouldNotPrintNotesOfMeal() {
		Meal meal = Meal.builder().oid(OID).notes("felt dizzy").build();

		assertThat(meal.toString()).contains(OID.toString()).doesNotContain("dizzy");
	}

	@Test
	void shouldNotPrintNotesOfMealDto() {
		MealDTO dto = MealDTO.builder().oid(OID).notes("felt dizzy").build();

		assertThat(dto.toString()).contains(OID.toString()).doesNotContain("dizzy");
	}

	@Test
	void shouldNotPrintPersonalDataOfBuilders() {
		assertThat(User.builder().firstName("Ada").middleName("King").lastName("Lovelace").username("Countess")
				.email("ada@example.com").birthDate(BIRTH_DATE).height(HEIGHT).toString()).contains("UserBuilder")
				.doesNotContain(USER_VALUES);
		assertThat(HealthMetric.builder().weight(WEIGHT).bmi(BMI).toString()).contains("HealthMetricBuilder")
				.doesNotContain(METRIC_VALUES);
		assertThat(HealthMetricDTO.builder().weight(WEIGHT).bmi(BMI).toString()).contains("HealthMetricDTOBuilder")
				.doesNotContain(METRIC_VALUES);
		assertThat(Meal.builder().notes("felt dizzy").toString()).contains("MealBuilder").doesNotContain("dizzy");
		assertThat(MealDTO.builder().notes("felt dizzy").toString()).contains("MealDTOBuilder").doesNotContain("dizzy");
	}
}
