/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class DiaryMigrationTest {

	private static final String FOREIGN_KEYS_QUERY = """
			SELECT DISTINCT tc.table_schema || '.' || tc.table_name || ' -> ' || ccu.table_schema || '.' || ccu.table_name
			FROM information_schema.table_constraints tc
			JOIN information_schema.key_column_usage kcu
			  ON tc.constraint_schema = kcu.constraint_schema
			 AND tc.constraint_name = kcu.constraint_name
			 AND tc.table_name = kcu.table_name
			JOIN information_schema.constraint_column_usage ccu
			  ON tc.constraint_schema = ccu.constraint_schema
			 AND tc.constraint_name = ccu.constraint_name
			WHERE tc.constraint_type = 'FOREIGN KEY'
			""";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void shouldNotHaveCrossSchemaForeignKeysInAnyModule() {
		List<String> crossSchemaForeignKeys = jdbcTemplate.queryForList(FOREIGN_KEYS_QUERY + """
				  AND tc.table_schema IN ('auth', 'diary', 'localization', 'nutrition', 'recipe')
				  AND ccu.table_schema <> tc.table_schema
				""", String.class);

		assertThat(crossSchemaForeignKeys).isEmpty();
	}

	@Test
	void shouldKeepForeignKeysInsideDiary() {
		List<String> diaryForeignKeys = jdbcTemplate.queryForList(FOREIGN_KEYS_QUERY + """
				  AND tc.table_schema = 'diary'
				  AND ccu.table_schema = 'diary'
				""", String.class);

		assertThat(diaryForeignKeys).containsExactlyInAnyOrder(
				"diary.meals -> diary.meal_types",
				"diary.meal_items -> diary.meals");
	}

}
