package com.webapplication.ss_app.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Entity
@Table(name = "plan")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Plan {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@Column(nullable = false, unique = true, length = 40)
	private String code;

	@Column(nullable = false, length = 80)
	private String name;

	@Column(name = "price_cop", nullable = false)
	private long priceCop;

	@Column(name = "max_profiles", nullable = false)
	private int maxProfiles;

	@Column(name = "included_boosts", nullable = false)
	private int includedBoosts;

	@Column(name = "max_photos", nullable = false)
	private int maxPhotos = 3;

	@Column(nullable = false)
	private boolean analytics = false;

	@Column(nullable = false)
	private boolean active = true;

	@Column(nullable = false, length = 20)
	private String audience = "INDEPENDENT";

	@Column(length = 500)
	private String features;

	@Column(nullable = false)
	private boolean featured = false;

	@Column(name = "cta_label", length = 80)
	private String ctaLabel;

	@Column(name = "cta_route", length = 120)
	private String ctaRoute;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
