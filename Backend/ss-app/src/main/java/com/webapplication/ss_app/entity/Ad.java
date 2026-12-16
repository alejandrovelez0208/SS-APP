package com.webapplication.ss_app.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.Orientation;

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

@Data
@Entity
@Table(name = "ad")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Ad {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "profile_id", nullable = false)
	private Profile profile;

	@Column(nullable = false, length = 70)
	private String title;

	@Column(length = 70)
	private String titleEn;

	@Column(nullable = false, unique = true, length = 180)
	private String slug;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AdStatus status = AdStatus.DRAFT;

	@Column(length = 120)
	private String city;

	@Column(name = "zone_slug", length = 80)
	private String zoneSlug;

	@Column(length = 200)
	private String summary;

	@Column(name = "summary_en", length = 280)
	private String summaryEn;

	@Column(length = 2000)
	private String description;

	@Column(name = "description_en", length = 2000)
	private String descriptionEn;

	@Column(name = "price_from", precision = 12, scale = 2)
	private BigDecimal priceFrom;

	@Column(nullable = false, length = 3)
	private String currency = "COP";

	@Column(name = "available_all_day", nullable = false)
	private boolean availableAllDay = false;

	@Column(name = "schedule_from")
	private LocalTime scheduleFrom;

	@Column(name = "schedule_to")
	private LocalTime scheduleTo;

	// Datos fisicos del anuncio copiados desde el perfil al crear y editables por anuncio (RF-38)
	@Column(name = "hair_color")
	private String hairColor;

	@Column(name = "height_cm")
	private Integer heightCm;

	@Column(name = "weight_kg")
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

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "cover_photo_id")
	private ProfilePhoto coverPhoto;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(name = "moderation_reason", length = 255)
	private String moderationReason;

	@Column(name = "featured_until")
	private Instant featuredUntil;

	@Column(name = "available_now_until")
	private Instant availableNowUntil;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "ad_service", joinColumns = @JoinColumn(name = "ad_id"), inverseJoinColumns = @JoinColumn(name = "catalog_id"))
	private Set<Catalog> services = new HashSet<>();

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "ad_modality", joinColumns = @JoinColumn(name = "ad_id"), inverseJoinColumns = @JoinColumn(name = "catalog_id"))
	private Set<Catalog> modalities = new HashSet<>();

	@OneToMany(mappedBy = "ad", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("sortOrder ASC")
	private List<AdPhoto> photos = new ArrayList<>();

	@PrePersist
	void onCreate() {
		createdAt = updatedAt = Instant.now();
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}
}
