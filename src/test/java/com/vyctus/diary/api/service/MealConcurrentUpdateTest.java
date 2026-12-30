/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.diary.internal.entity.Meal;
import com.vyctus.nutrition.TestFoods;
import com.vyctus.nutrition.api.service.FoodService;

import jakarta.persistence.EntityManager;

/**
 * A conflict on a meal has to be found on the meal itself, before its items are written: otherwise the caller gets a
 * constraint violation instead of an OptimisticLockingFailureException (GitHub issue #70). Not transactional; removes
 * its own data.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class MealConcurrentUpdateTest {

	@Autowired
	private UserService userService;

	@Autowired
	private MealService mealService;

	@Autowired
	private FoodService foodService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager em;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private UUID foodOid;
	private UUID userOid;
	private UUID mealOid;

	@BeforeEach
	void setUp() {
		UserDTO user = new UserDTO();
		user.setFirstName("Ada");
		user.setLastName("Concurrent");
		user.setEmail("ada.meal@example.com");
		user.setBirthDate(Date.valueOf("1990-01-01"));
		user.setHeight(new BigDecimal("170.0"));
		this.foodOid = TestFoods.insertFood(foodService, "80.00");
		this.userOid = userService.insert(user).getOid();
		this.mealOid = mealService.insert(MealDTO.builder().userOid(userOid).mealType("LUNCH")
				.mealDate(Date.valueOf("2026-12-29")).mealTime(Time.valueOf("12:30:00"))
				.mealItems(new ArrayList<>(List.of(newItem()))).build()).getOid();
	}

	@AfterEach
	void tearDown() {
		mealService.deleteByOid(mealOid);
		userService.deleteByOid(userOid);
		TestFoods.deleteFood(jdbcTemplate, foodOid);
	}

	@Test
	void shouldRejectUpdateWithNewItemWhenMealIsDeletedAtTheSameTime() {
		TransactionTemplate second = new TransactionTemplate(transactionManager);
		TransactionTemplate first = new TransactionTemplate(transactionManager);
		first.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

		second.executeWithoutResult(status -> {
			MealDTO mine = mealService.findMealByOid(mealOid).orElseThrow();
			first.executeWithoutResult(other -> mealService.deleteByOid(mealOid));
			mine.getMealItems().add(newItem());

			assertThatThrownBy(() -> mealService.update(mealOid, mine))
					.isInstanceOf(OptimisticLockingFailureException.class);
			status.setRollbackOnly();
		});

		assertThat(mealService.findMealByOid(mealOid)).isEmpty();
	}

	@Test
	void shouldRejectUpdateWhenItemsAreReplacedAfterMealIsLoaded() {
		TransactionTemplate second = new TransactionTemplate(transactionManager);
		TransactionTemplate first = new TransactionTemplate(transactionManager);
		first.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		MealDTO mine = mealService.findMealByOid(mealOid).orElseThrow();

		second.executeWithoutResult(status -> {
			em.find(Meal.class, mealOid); // loads the meal without its items, as the update does
			first.executeWithoutResult(other -> {
				MealDTO theirs = mealService.findMealByOid(mealOid).orElseThrow();
				theirs.setMealItems(new ArrayList<>(List.of(newItem())));
				mealService.update(mealOid, theirs);
			});

			assertThatThrownBy(() -> mealService.update(mealOid, mine))
					.isInstanceOf(OptimisticLockingFailureException.class);
			status.setRollbackOnly();
		});
	}

	private MealItemDTO newItem() {
		return MealItemDTO.builder().foodOid(foodOid).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal("100.00")).calories(new BigDecimal("80.00")).build();
	}
}
