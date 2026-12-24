package com.vyctus.nutrition.api.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreparationStateDTO {

	private String  name;
	private String  description;
	private boolean enabled;
}
