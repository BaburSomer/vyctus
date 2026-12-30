/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.recipe.internal.entity.Recipe;

public interface RecipeRepository extends JpaRepository<Recipe, UUID> {

	@Query("SELECT r FROM Recipe r WHERE r.enabled = true ORDER BY r.name")
	List<Recipe> listEnabledRecipes();

	/** Without regard to case and to the kind of i, with the expression of the unique index of V39. */
	@Query(nativeQuery = true, value = """
			SELECT oid FROM recipe.recipes
			WHERE lower(translate(name, 'İIı', 'iii') COLLATE "und-x-icu")
			    = lower(translate(CAST(:name AS varchar), 'İIı', 'iii') COLLATE "und-x-icu")
			""")
	Optional<UUID> retrieveOidForName(String name);

	/** true when the recipe in the database has another version or no longer exists. */
	@Query("SELECT COUNT(r) = 0 FROM Recipe r WHERE r.oid = :oid AND r.version = :version")
	boolean isOutdated(UUID oid, Integer version);
}
