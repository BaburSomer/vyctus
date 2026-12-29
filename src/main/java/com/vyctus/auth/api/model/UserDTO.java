package com.vyctus.auth.api.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.Set;
import java.util.UUID;

import lombok.Data;
import lombok.ToString;

@Data
public class UserDTO {

	private UUID         oid;
	@ToString.Exclude
	private String       firstName;
	@ToString.Exclude
	private String       middleName;
	@ToString.Exclude
	private String       lastName;
	@ToString.Exclude
	private String       username;
	@ToString.Exclude
	private String       email;
	@ToString.Exclude
	private Date         birthDate;
	@ToString.Exclude
	private BigDecimal   height;
	private Set<RoleDTO> roles;
	
	/* Audit fields */
	private Integer   version;
}