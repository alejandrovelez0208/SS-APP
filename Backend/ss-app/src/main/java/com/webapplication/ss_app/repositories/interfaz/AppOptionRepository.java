package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.AppOption;

public interface AppOptionRepository extends JpaRepository<AppOption, Long> {

	List<AppOption> findByActiveTrueOrderByGroupCodeAscSortOrderAscLabelAsc();

	List<AppOption> findAllByOrderByGroupCodeAscSortOrderAscLabelAsc();

	Optional<AppOption> findByGroupCodeAndOptionValue(String groupCode, String optionValue);
}