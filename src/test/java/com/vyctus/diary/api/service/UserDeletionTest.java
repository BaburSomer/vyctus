/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.api.model.HealthMetricDTO;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.diary.internal.repository.HealthMetricRepository;
import com.vyctus.diary.internal.repository.MealRepository;
import com.vyctus.nutrition.TestFoods;
import com.vyctus.nutrition.api.service.FoodService;

/**
 * Deleting a user deletes the diary data in the same transaction (GitHub issue #72). Not transactional, so that the
 * rollback is real; removes its own data.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class UserDeletionTest {

	@Autowired
	private UserService userService;

	@Autowired
	private MealService mealService;

	@Autowired
	private HealthMetricService healthMetricService;

	@Autowired
	private FoodService foodService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private MealRepository mealRepo;

	@MockitoSpyBean
	private HealthMetricRepository healthMetricRepo;

	private final List<UUID> insertedOids = new ArrayList<>();

	private UUID foodOid;
	private UUID userOid;
	private UUID otherUserOid;

	@BeforeEach
	void setUp() {
		this.foodOid      = TestFoods.insertFood(foodService, "80.00");
		this.userOid      = insertUserWithDiaryData("Ada");
		this.otherUserOid = insertUserWithDiaryData("Grace");
	}

	@AfterEach
	void tearDown() {
		reset(healthMetricRepo); // deleteByOid must work again
		for (UUID oid : insertedOids) {
			mealRepo.deleteAll(mealRepo.retrieveMealsForUser(oid));
			healthMetricRepo.deleteAll(healthMetricRepo.retrieveHealthMetricsForUser(oid));
			userService.deleteByOid(oid);
		}
		TestFoods.deleteFood(jdbcTemplate, foodOid);
	}

	@Test
	void shouldDeleteMealsAndHealthMetricsOfDeletedUser() {
		assertThat(userService.deleteByOid(userOid)).isTrue();

		assertThat(userService.findUserByOid(userOid)).isEmpty();
		assertThat(mealRepo.retrieveMealsForUser(userOid)).isEmpty();
		assertThat(healthMetricRepo.retrieveHealthMetricsForUser(userOid)).isEmpty();
	}

	@Test
	void shouldKeepDiaryDataOfOtherUsers() {
		userService.deleteByOid(userOid);

		assertThat(userService.findUserByOid(otherUserOid)).isPresent();
		assertThat(mealRepo.retrieveMealsForUser(otherUserOid)).hasSize(1);
		assertThat(healthMetricRepo.retrieveHealthMetricsForUser(otherUserOid)).hasSize(1);
	}

	@Test
	void shouldKeepUserAndMealsWhenDiaryDeletionFails() {
		doThrow(new QueryTimeoutException("Test")).when(healthMetricRepo).deleteByUserOid(userOid);

		assertThatThrownBy(() -> userService.deleteByOid(userOid)).isInstanceOf(QueryTimeoutException.class);

		assertThat(userService.findUserByOid(userOid)).isPresent();
		assertThat(mealRepo.retrieveMealsForUser(userOid)).hasSize(1);
		assertThat(healthMetricRepo.retrieveHealthMetricsForUser(userOid)).hasSize(1);
	}

	private UUID insertUserWithDiaryData(String firstName) {
		UserDTO user = new UserDTO();
		user.setFirstName(firstName);
		user.setLastName("Deletion");
		user.setEmail(firstName + ".deletion@example.com");
		user.setBirthDate(Date.valueOf(LocalDate.of(1990, 1, 1)));
		user.setHeight(new BigDecimal("170.0"));
		UUID oid = userService.insert(user).getOid();
		insertedOids.add(oid);

		MealItemDTO item = MealItemDTO.builder().foodOid(foodOid).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal("100.00"))
				.calories(new BigDecimal("80.00")).build();
		mealService.insert(MealDTO.builder().userOid(oid).mealType("LUNCH").mealDate(Date.valueOf(LocalDate.of(2026, 12, 28)))
				.mealTime(Time.valueOf(LocalTime.of(12, 30))).mealItems(new ArrayList<>(List.of(item))).build());
		healthMetricService.insert(HealthMetricDTO.builder().userOid(oid).weight(new BigDecimal("70.00"))
				.measurementTime(Timestamp.valueOf(LocalDateTime.of(2026, 12, 28, 8, 0))).build());
		return oid;
	}
}
