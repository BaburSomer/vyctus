/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

import com.vyctus.auth.api.service.impl.RoleServiceImpl;
import com.vyctus.auth.api.service.impl.UserPreferenceServiceImpl;
import com.vyctus.auth.api.service.impl.UserServiceImpl;
import com.vyctus.config.PostgresTestConfiguration;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class AuthServiceBeanTest {

	@Autowired
	private ApplicationContext context;

	@Test
	void shouldProvideRoleServiceBean() {
		assertThat(context.getBeanProvider(RoleService.class).getIfAvailable())
				.isInstanceOf(RoleServiceImpl.class);
	}

	@Test
	void shouldProvideUserServiceBean() {
		assertThat(context.getBeanProvider(UserService.class).getIfAvailable())
				.isInstanceOf(UserServiceImpl.class);
	}

	@Test
	void shouldProvideUserPreferenceServiceBean() {
		assertThat(context.getBeanProvider(UserPreferenceService.class).getIfAvailable())
				.isInstanceOf(UserPreferenceServiceImpl.class);
	}

}
