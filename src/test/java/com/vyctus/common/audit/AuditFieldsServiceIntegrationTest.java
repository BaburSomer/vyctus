/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.service.RoleService;
import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.diary.api.service.MealService;
import com.vyctus.nutrition.TestFoods;
import com.vyctus.nutrition.api.service.FoodService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class AuditFieldsServiceIntegrationTest {

	@Autowired
	private RoleService roleService;

	@Autowired
	private MealService mealService;

	@Autowired
	private FoodService foodService;

	@Autowired
	private EntityManager em;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void shouldSetCreatedByWhenRoleIsInsertedThroughService() {
		RoleDTO inserted = roleService.insert(newRole("AUDITOR"));
		em.flush();

		assertThat(column("auth.roles", "created_by", inserted.getOid())).isEqualTo("system");
		assertThat(column("auth.roles", "updated_by", inserted.getOid())).isNull();
	}

	@Test
	void shouldSetUpdatedByWhenRoleIsUpdatedThroughService() {
		RoleDTO inserted = roleService.insert(newRole("AUDITOR"));
		em.flush();

		RoleDTO changed = newRole("CHIEF_AUDITOR");
		changed.setVersion(inserted.getVersion());
		roleService.update(inserted.getOid(), changed);
		em.flush();

		assertThat(column("auth.roles", "updated_by", inserted.getOid())).isEqualTo("system");
	}

	@Test
	void shouldSetCreatedByOnMealAndItemsWhenMealIsInsertedThroughService() {
		UUID userOid = jdbcTemplate.queryForObject(
				"SELECT oid FROM auth.users WHERE created_by = 'ADMIN' ORDER BY height DESC LIMIT 1", UUID.class);
		MealDTO meal = MealDTO.builder().userOid(userOid).mealType("BREAKFAST")
				.mealDate(Date.valueOf(LocalDate.of(2026, 12, 24))).mealTime(Time.valueOf(LocalTime.of(8, 0)))
				.mealItems(List.of(MealItemDTO.builder().foodOid(TestFoods.insertFood(foodService, "120.00"))
						.preparationState("RAW").unit("GRAM")
						.amount(new BigDecimal("100.00")).calories(new BigDecimal("120.00")).build()))
				.build();

		MealDTO inserted = mealService.insert(meal);
		em.flush();

		assertThat(column("diary.meals", "created_by", inserted.getOid())).isEqualTo("system");
		assertThat(jdbcTemplate.queryForList(
				"SELECT created_by FROM diary.meal_items WHERE meal_oid = ?", String.class, inserted.getOid()))
				.containsExactly("system");
	}

	private RoleDTO newRole(String name) {
		RoleDTO dto = new RoleDTO();
		dto.setName(name);
		dto.setDescription("Audit test role");
		return dto;
	}

	private String column(String table, String column, UUID oid) {
		return jdbcTemplate.queryForObject("SELECT " + column + " FROM " + table + " WHERE oid = ?", String.class, oid);
	}

}
