/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class PostgresConnectionTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void connectsToTestContainer() {
        Integer one = jdbcTemplate.queryForObject("select 1", Integer.class);
        assertThat(one).isEqualTo(1);
        
        String dateStyle = jdbcTemplate.queryForObject("show datestyle", String.class);
        // the PostgreSQL default: the migrations must not depend on the date style of the database (#71)
        assertThat(dateStyle).contains("MDY");

        String database = jdbcTemplate.queryForObject("select current_database()", String.class);
        assertThat(database).isEqualTo("vyctus_test");
    }
}