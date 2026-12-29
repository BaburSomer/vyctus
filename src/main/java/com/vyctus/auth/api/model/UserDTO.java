package com.vyctus.auth.api.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.Set;
import java.util.UUID;

import lombok.Data;

@Data
public class UserDTO {

	private UUID         oid;
	private String       firstName;
	private String       middleName;
	private String       lastName;
	private String       username;
	private String       email;
	private Date         birthDate;
	private BigDecimal   height;
	private Set<RoleDTO> roles;
	
	/* Audit fields */
	private Integer   version;
}