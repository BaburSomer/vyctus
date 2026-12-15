package com.vyctus.localization.api.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TranslationDTO {

	private String  key;
	private String  localeId;
	private String  translation;
}
