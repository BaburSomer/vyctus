/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.api.service.impl.HealthMetricServiceImpl;
import com.vyctus.diary.api.service.impl.MealServiceImpl;
import com.vyctus.diary.api.service.impl.MealTypeServiceImpl;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class DiaryServiceBeanTest {

	@Autowired
	private ApplicationContext context;

	@Test
	void shouldProvideMealTypeServiceBean() {
		assertThat(context.getBeanProvider(MealTypeService.class).getIfAvailable())
				.isInstanceOf(MealTypeServiceImpl.class);
	}

	@Test
	void shouldProvideHealthMetricServiceBean() {
		assertThat(context.getBeanProvider(HealthMetricService.class).getIfAvailable())
				.isInstanceOf(HealthMetricServiceImpl.class);
	}

	@Test
	void shouldProvideMealServiceBean() {
		assertThat(context.getBeanProvider(MealService.class).getIfAvailable())
				.isInstanceOf(MealServiceImpl.class);
	}

}
