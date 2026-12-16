package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.entity.PaymentOrder;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.CreditPackRepository;
import com.webapplication.ss_app.repositories.interfaz.PaymentOrderRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.VerificationDocumentStorage;

@ExtendWith(MockitoExtension.class)
class PaymentOrderServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private CreditPackRepository packRepository;

	@Mock
	private PaymentOrderRepository orderRepository;

	@Mock
	private VerificationDocumentStorage storage;

	@Mock
	private CreditService creditService;

	@Mock
	private ModerationAuditService moderationAuditService;

	@Mock
	private FunnelService funnelService;

	private PaymentOrderService service;

	@BeforeEach
	void setUp() {
		service = new PaymentOrderService(userRepository, packRepository, orderRepository, storage, creditService,
				moderationAuditService, funnelService);
	}

	@Test
	void approvingAnOrderCreditsTheAccount() {
		PaymentOrder order = new PaymentOrder();
		order.setId(5L);
		order.setAccountId(10L);
		order.setCredits(3);
		order.setStatus("PENDING");

		when(orderRepository.findById(5L)).thenReturn(Optional.of(order));
		when(orderRepository.save(any(PaymentOrder.class))).thenReturn(order);

		service.decide(5L, true, "ok", "admin@test.com");

		assertEquals("APPROVED", order.getStatus());
		verify(creditService).credit(10L, 3, "PURCHASE", "order:5");
	}

	@Test
	void cannotApproveTheSameOrderTwice() {
		PaymentOrder order = new PaymentOrder();
		order.setId(5L);
		order.setStatus("APPROVED");

		when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

		try {
			service.decide(5L, true, null, "admin@test.com");
		} catch (BusinessRuleException expected) {
			// expected
		}

		verify(creditService, never()).credit(any(), any(Integer.class), any(), any());
	}
}
