package com.vyctus.nutrition.internal.entity;

import static com.vyctus.nutrition.internal.entity.UnitType.I18N_KEY_PATTERN;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.vyctus.common.audit.AuditFieldsListener;
import com.vyctus.common.audit.Auditable;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * A food with its nutrition profiles per preparation state (aggregate root).
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@EntityListeners(AuditFieldsListener.class)
@Table(name = "foods", schema = "nutrition")
public class Food implements Auditable {

	@Id
	@GeneratedValue(generator = "UUID")
	@UuidGenerator
	@Column(name = "oid", updatable = false, nullable = false)
	private UUID oid;

	@NotNull
	@Size(max = 50)
	@Pattern(regexp = I18N_KEY_PATTERN)
	@Column(name = "food_category", length = 50, nullable = false)
	private String foodCategory;

	@NotBlank
	@Size(max = 100)
	@Column(name = "name", length = 100, nullable = false, unique = true)
	private String name;

	@Size(max = 100)
	@Column(name = "alternate_name", length = 100)
	private String alternateName;

	@Column(name = "description")
	private String description;

	@Builder.Default
	@Column(name = "enabled", nullable = false)
	private boolean enabled = true;

	@Valid
	@ToString.Exclude
	@Builder.Default
	@OneToMany(mappedBy = "food", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<FoodNutritionProfile> nutritionProfiles = new ArrayList<>();

	/* Audit fields */
	@Version
	private Integer version;

	@CreationTimestamp
	private Timestamp created;

	@NotBlank
	@Size(max = 50)
	@Column(length = 50)
	private String createdBy;

	@UpdateTimestamp
	private Timestamp updated;

	@Size(max = 50)
	@Column(length = 50)
	private String updatedBy;

	public void addNutritionProfile(FoodNutritionProfile profile) {
		profile.setFood(this);
		nutritionProfiles.add(profile);
	}

	public void removeNutritionProfile(FoodNutritionProfile profile) {
		nutritionProfiles.remove(profile);
		profile.setFood(null);
	}
}
