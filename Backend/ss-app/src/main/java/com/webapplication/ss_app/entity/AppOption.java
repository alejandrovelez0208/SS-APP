package com.webapplication.ss_app.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "app_option")
public class AppOption {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "group_code", nullable = false, length = 60)
	private String groupCode;

	@Column(name = "option_value", nullable = false, length = 80)
	private String optionValue;

	@Column(nullable = false, length = 160)
	private String label;

	@Column(length = 500)
	private String description;

	@Column(name = "image_url", length = 300)
	private String imageUrl;

	@Column(length = 80)
	private String icon;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder = 0;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt = Instant.now();

	@PrePersist
	@PreUpdate
	void touch() {
		updatedAt = Instant.now();
	}
}