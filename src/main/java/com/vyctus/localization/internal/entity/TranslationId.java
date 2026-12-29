package com.vyctus.localization.internal.entity;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@AllArgsConstructor
@EqualsAndHashCode
@NoArgsConstructor
@Getter
public class TranslationId implements Serializable {

	private static final long serialVersionUID = 7535409108913582689L;

	/** Key of a translation: UPPER_SNAKE_CASE, e.g. DESCR_BREAKFAST. */
	public static final String I18N_KEY_PATTERN = "^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$";

	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "key", length = 50, updatable = false, nullable = false)
	private String key;

	@Column(name = "locale_id", length = 20, nullable = false)
	private String localeId;

}