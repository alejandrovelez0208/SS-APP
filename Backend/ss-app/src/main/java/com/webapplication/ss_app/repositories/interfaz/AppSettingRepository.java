package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.AppSetting;

public interface AppSettingRepository extends JpaRepository<AppSetting, String> {

	List<AppSetting> findAllByOrderBySettingKeyAsc();
}