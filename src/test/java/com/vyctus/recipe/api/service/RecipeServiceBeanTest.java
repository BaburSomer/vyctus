/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.recipe.api.service.impl.RecipeServiceImpl;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class RecipeServiceBeanTest {

	@Autowired
	private ApplicationContext context;

	@Test
	void shouldProvideRecipeServiceBean() {
		assertThat(context.getBeanProvider(RecipeService.class).getIfAvailable()).isInstanceOf(RecipeServiceImpl.class);
	}
}
