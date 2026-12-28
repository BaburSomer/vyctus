/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.api.model.HealthMetricDTO;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;

import jakarta.persistence.EntityManager;

/**
 * Inserts and read-change-write round trips through the real services and PostgreSQL (GitHub issue #69).
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class DiaryServiceRoundTripTest {

	@Autowired
	private UserService userService;

	@Autowired
	private MealService mealService;

	@Autowired
	private HealthMetricService healthMetricService;

	@Autowired
	private EntityManager em;

	private UUID userOid;

	@BeforeEach
	void setUp() {
		UserDTO user = new UserDTO();
		user.setFirstName("Ada");
		user.setLastName("Roundtrip");
		user.setBirthDate(Date.valueOf(LocalDate.of(1990, 1, 1)));
		user.setHeight(new BigDecimal("170.0"));
		this.userOid = userService.insert(user).getOid();
		flushAndClear();
	}

	@Test
	void shouldInsertMealWithNewOidWhenDtoCarriesUnknownOid() {
		MealDTO dto = newMeal("LUNCH", newItem("80.00"));
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		MealDTO inserted = mealService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(mealService.findMealByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertMealWithNewOidWhenDtoCarriesOidAndVersionOfExistingMeal() {
		MealDTO existing = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO dto = newMeal("DINNER", newItem("150.00"));
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		MealDTO inserted = mealService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(mealService.findMealByOid(existing.getOid())).contains(existing);
		assertThat(mealService.findMealByOid(inserted.getOid()).orElseThrow().getMealType()).isEqualTo("DINNER");
	}

	@Test
	void shouldInsertCopyOfMealWithItemsOfExistingMeal() {
		MealDTO existing = insertAndReadBack(newMeal("LUNCH", newItem("80.00")));
		MealDTO copy = newMeal("DINNER", existing.getMealItems().get(0));

		MealDTO inserted = mealService.insert(copy);
		flushAndClear();

		assertThat(mealService.findMealByOid(existing.getOid())).contains(existing);
		MealDTO found = mealService.findMealByOid(inserted.getOid()).orElseThrow();
		assertThat(found.getMealItems()).singleElement().satisfies(item -> {
			assertThat(item.getOid()).isNotEqualTo(existing.getMealItems().get(0).getOid());
			assertThat(item.getCalories()).isEqualByComparingTo("80.00");
		});
	}

	@Test
	void shouldInsertHealthMetricWithNewOidWhenDtoCarriesUnknownOid() {
		HealthMetricDTO dto = newHealthMetric(8, "70.00");
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		HealthMetricDTO inserted = healthMetricService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(healthMetricService.findHealthMetricByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertHealthMetricWithNewOidWhenDtoCarriesOidAndVersionOfExistingHealthMetric() {
		HealthMetricDTO existing = healthMetricService.insert(newHealthMetric(8, "70.00"));
		flushAndClear();
		HealthMetricDTO dto = newHealthMetric(20, "71.00");
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		HealthMetricDTO inserted = healthMetricService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(healthMetricService.findHealthMetricByOid(existing.getOid()).orElseThrow().getWeight())
				.isEqualByComparingTo("70.00");
		assertThat(healthMetricService.findHealthMetricByOid(inserted.getOid()).orElseThrow().getWeight())
				.isEqualByComparingTo("71.00");
	}

	private MealDTO insertAndReadBack(MealDTO meal) {
		MealDTO inserted = mealService.insert(meal);
		flushAndClear();
		MealDTO found = mealService.findMealByOid(inserted.getOid()).orElseThrow();
		flushAndClear();
		return found;
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}

	private MealDTO newMeal(String mealType, MealItemDTO... items) {
		return MealDTO.builder().userOid(userOid).mealType(mealType).mealDate(Date.valueOf(LocalDate.of(2026, 12, 28)))
				.mealTime(Time.valueOf(LocalTime.of(12, 30))).mealItems(new ArrayList<>(List.of(items))).build();
	}

	private static MealItemDTO newItem(String calories) {
		return MealItemDTO.builder().foodOid(UUID.randomUUID()).unit("GRAM").amount(new BigDecimal("100.00"))
				.calories(new BigDecimal(calories)).build();
	}

	private HealthMetricDTO newHealthMetric(int hour, String weight) {
		return HealthMetricDTO.builder().userOid(userOid).weight(new BigDecimal(weight))
				.measurementTime(Timestamp.valueOf(LocalDateTime.of(2026, 12, 28, hour, 0))).build();
	}
}
