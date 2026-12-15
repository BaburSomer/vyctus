package com.vyctus.localization.api.model;

import lombok.Data;

@Data
public class LocaleDTO {

	private String  localeId;
	private String  name;
	private String  description;
	private String  fallbackLocaleId;
	private boolean active;
}
