package com.webapplication.ss_app.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.Orientation;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Perfil = "quien es": identidad, datos fisicos por defecto, contacto,
 * libreria de fotos y verificacion. Los datos del anuncio viven en {@link Ad}.
 */
@Data
@Entity
@Table(name = "profile")
public class Profile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_id", nullable = false)
	private Account account;

	@Column(nullable = false, length = 100)
	private String profileName;

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private Gender gender;

	/** RF-39: fecha privada; nunca se expone en la API publica. */
	@Column(name = "birth_date")
	private LocalDate birthDate;

	@Column(name = "birth_date_estimated", nullable = false)
	private boolean birthDateEstimated = false;

	// Datos fisicos por defecto reutilizables por los anuncios (RF-38)
	private String hairColor;

	private Integer heightCm;

	private Integer weightKg;

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private Orientation orientation;

	@Column(name = "bust_cm")
	private Integer bustCm;

	@Column(name = "waist_cm")
	private Integer waistCm;

	@Column(name = "hips_cm")
	private Integer hipsCm;

	private String country;

	@Column(length = 100)
	private String nationality;

	@Column(name = "phone_country_code", length = 10)
	private String phoneCountryCode;

	@Column(length = 255)
	private String website;

	@Column(length = 30)
	private String phoneNumber;

	@Column(name = "contact_instructions", length = 300)
	private String contactInstructions;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "profile_channels", joinColumns = @JoinColumn(name = "profile_id"), inverseJoinColumns = @JoinColumn(name = "catalog_id"))
	private Set<Catalog> channels = new HashSet<>();

	@OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("sortOrder ASC")
	private List<ProfilePhoto> photos = new ArrayList<>();

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ProfileStatus status = ProfileStatus.DRAFT;

	@Enumerated(EnumType.STRING)
	@Column(name = "verification_status", nullable = false, length = 20)
	private VerificationStatus verificationStatus = VerificationStatus.PENDING;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "owner_identity_id")
	private VerifiedIdentity ownerIdentity;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "completed_at")
	private Instant completedAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "verification_level", nullable = false, length = 30)
	private com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel verificationLevel = com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.NONE;

	@Column(name = "photos_verified_at")
	private Instant photosVerifiedAt;

	@Column(name = "age_verified_at")
	private Instant ageVerifiedAt;

	@Column(name = "identity_verified_at")
	private Instant identityVerifiedAt;

	@PrePersist
	void onCreate() {
		createdAt = updatedAt = Instant.now();
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public boolean isVisible() {
		return status == ProfileStatus.ACTIVE && verificationStatus == VerificationStatus.VERIFIED
				&& verificationLevel != null && verificationLevel.canPublish();
	}
}
