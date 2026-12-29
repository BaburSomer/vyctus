package com.vyctus.auth.internal.entity;

import com.vyctus.common.audit.AuditFieldsListener;
import com.vyctus.common.audit.Auditable;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@EntityListeners(AuditFieldsListener.class)
@Table(name = "users", schema = "auth")
public class User implements Auditable {

	/** First and last name together, plus a number. */
	private static final int USERNAME_MAX_LENGTH = 110;

	@Id
	@GeneratedValue(generator = "UUID")
	@UuidGenerator
	@Column(name = "oid", updatable = false, nullable = false)
	private UUID oid;

	@NotNull
	@NotBlank
	@Size(max = 50)
	@Column(length = 50)
	@ToString.Exclude
	private String firstName;

	@Size(max = 50)
	@Column(length = 50)
	@ToString.Exclude
	private String middleName;

	@NotNull
	@NotBlank
	@Size(max = 50)
	@Column(length = 50)
	@ToString.Exclude
	private String lastName;

	/** Unique without regard to case; the service generates it when it is missing. */
	@Size(max = USERNAME_MAX_LENGTH)
	@Column(length = USERNAME_MAX_LENGTH)
	@ToString.Exclude
	private String username;

	/** Unique without regard to case. Required by the service only: users from before #72 have none. */
	@Email
	@Size(max = 254)
	@Column(length = 254)
	@ToString.Exclude
	private String email;

	@NotNull
	@Column(name = "birthdate")
	@ToString.Exclude
	private Date birthDate;

	@NotNull
	@ToString.Exclude
	private BigDecimal height;

	@ToString.Exclude
	@OneToMany(mappedBy = "user")
	private final Set<UserRole> userRoles = new HashSet<>();

   public void addRole(Role role) {
       UserRole userRole = new UserRole();
       userRole.setUser(this);
       userRole.setRole(role);
       userRoles.add(userRole);
   }
	
	/* Audit fields */
	@Version
	private Integer version;

/*	Hibernate manages both fields:
		- @CreationTimestamp: Hibernate generates the creation timestamp.
		- @Version: Hibernate manages the optimistic-locking version.
		However, Jakarta Bean Validation can run before Hibernate has populated these fields.

		Consequently:
		1. Validation sees created == null and rejects the entity.
		2. If you manually set created, validation then sees version == null and rejects it.
 */
//	@NotNull
	@CreationTimestamp
	private Timestamp created;

	@NotNull
	@NotBlank
	@Size(max = 50)
	@Column(length = 50)
	private String createdBy;

	@UpdateTimestamp
	private Timestamp updated;

	@Size(max = 50)
	@Column(length = 50)
	private String updatedBy;
	
	@Override
	public User clone() {
		User cloned = new User();
			
		cloned.setOid(this.getOid());
		cloned.setFirstName(this.getFirstName());
		cloned.setMiddleName(this.getMiddleName());
		cloned.setLastName(this.getLastName());
		cloned.setUsername(this.getUsername());
		cloned.setEmail(this.getEmail());
		cloned.setBirthDate(this.getBirthDate());
		cloned.setHeight(this.getHeight());
		cloned.setVersion(this.getVersion());
		cloned.setCreated(this.getCreated());
		cloned.setCreatedBy(this.getCreatedBy());
		cloned.setUpdated(this.getUpdated());
		cloned.setUpdatedBy(this.getUpdatedBy());
				
		return cloned;
	}

	/** Lombok adds the rest; its own toString would print the personal data (#75). */
	public static class UserBuilder {

		@Override
		public String toString() {
			return "User.UserBuilder";
		}
	}
}
