package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.PaymentOrder;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {

	List<PaymentOrder> findByAccountIdOrderByCreatedAtDesc(Long accountId);

	List<PaymentOrder> findByStatusOrderByCreatedAtAsc(String status);

	List<PaymentOrder> findAllByOrderByCreatedAtDesc();

	boolean existsByAccountIdAndOrderTypeAndStatus(Long accountId, String orderType, String status);
}
