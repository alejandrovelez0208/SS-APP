package com.webapplication.ss_app.repositories.interfaz;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.GuaranteeRefund;

public interface GuaranteeRefundRepository extends JpaRepository<GuaranteeRefund, Long> {

	boolean existsByProfileIdAndPeriodStart(Long profileId, LocalDate periodStart);
}
