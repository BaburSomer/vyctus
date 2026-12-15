/**
 * @Autor: 	 Babür Somer
 * @Date:	 22.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.localization.internal.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.localization.internal.entity.Locale;

public interface LocaleRepository extends JpaRepository<Locale, String> {

	@Query("SELECT l FROM Locale l WHERE l.active = true")
	List<Locale> listAllActiveLocales();
}
