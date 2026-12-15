package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.CreditPack;

public interface CreditPackRepository extends JpaRepository<CreditPack, Long> {

	List<CreditPack> findByActiveTrueOrderByPriceCopAsc();
}
