package com.webapplication.ss_app.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "app_setting")
public class AppSetting {

	@Id
	@Column(name = "setting_key", length = 120)
	private String settingKey;

	@Column(name = "setting_value", columnDefinition = "TEXT")
	private String settingValue;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt = Instant.now();

	@PrePersist
	@PreUpdate
	void touch() {
		updatedAt = Instant.now();
	}
}