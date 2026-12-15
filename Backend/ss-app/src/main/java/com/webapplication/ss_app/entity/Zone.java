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
@Table(name = "zone")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Zone {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@Column(nullable = false, unique = true, length = 80)
	private String slug;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(nullable = false, length = 120)
	private String city;

	@Column(name = "city_slug", nullable = false, length = 80)
	private String citySlug;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "seo_title", length = 200)
	private String seoTitle;

	@Column(name = "seo_description", length = 300)
	private String seoDescription;

	@Column(name = "intro_text", length = 1000)
	private String introText;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
