package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;
import com.webapplication.ss_app.dtos.response.PaymentOrderDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.CreditPack;
import com.webapplication.ss_app.entity.PaymentOrder;
import com.webapplication.ss_app.entity.Plan;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.CreditPackRepository;
import com.webapplication.ss_app.repositories.interfaz.PaymentOrderRepository;
import com.webapplication.ss_app.repositories.interfaz.PlanRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;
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
	private PlanRepository planRepository;

	@Mock
	private SubscriptionService subscriptionService;

	@Mock
	private CreditService creditService;

	@Mock
	private ModerationAuditService moderationAuditService;

	@Mock
	private FunnelService funnelService;

	private PaymentOrderService service;

	@BeforeEach
	void setUp() {
		service = new PaymentOrderService(userRepository, packRepository, planRepository, orderRepository, storage,
				creditService, subscriptionService, moderationAuditService, funnelService);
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
	void approvingAPlanOrderAssignsSubscriptionForRequestedPeriod() {
		PaymentOrder order = new PaymentOrder();
		order.setId(6L);
		order.setAccountId(10L);
		order.setOrderType("PLAN");
		order.setPlanCode("PRO");
		order.setPeriodMonths(2);
		order.setStatus("PENDING");
		when(orderRepository.findById(6L)).thenReturn(Optional.of(order));
		when(orderRepository.save(any(PaymentOrder.class))).thenReturn(order);
		ArgumentCaptor<Instant> endsAt = ArgumentCaptor.forClass(Instant.class);

		Instant before = Instant.now();
		service.decide(6L, true, null, "admin@test.com");
		Instant after = Instant.now();

		assertEquals("APPROVED", order.getStatus());
		verify(subscriptionService).assignPlan(eq(10L), eq(PlanCode.INDEPENDENT_PRO),
				eq(SubscriptionStatus.ACTIVE), endsAt.capture());
		long expectedSeconds = Duration.ofDays(60).getSeconds();
		long min = before.plusSeconds(expectedSeconds).minusSeconds(1).getEpochSecond();
		long max = after.plusSeconds(expectedSeconds).plusSeconds(1).getEpochSecond();
		long actual = endsAt.getValue().getEpochSecond();
		assertTrue(actual >= min && actual <= max, "El fin de suscripcion debe ser ahora + 60 dias");
		verify(creditService, never()).credit(any(), any(Integer.class), any(), any());
	}

	@Test
	void createPlanOrderCalculatesTotalFromPlanPriceAndStoresProof() {
		User user = user(AccountType.INDEPENDENT);
		Plan plan = plan("PRO", 69000, "INDEPENDENT");
		when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(user));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("PRO")).thenReturn(Optional.of(plan));
		when(orderRepository.existsByAccountIdAndOrderTypeAndStatus(10L, "PLAN", "PENDING")).thenReturn(false);
		when(storage.store(any(MultipartFile.class), eq("payment-10"))).thenReturn("proof-key");
		when(orderRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> {
			PaymentOrder saved = invocation.getArgument(0);
			saved.setId(33L);
			return saved;
		});
		MultipartFile proof = new MockMultipartFile("file", "pago.pdf", "application/pdf", "%PDF-1.4".getBytes());

		PaymentOrderDto dto = service.createPlanOrder("ana@test.com", "PRO", 3, proof, "  Pago marzo  ");

		assertEquals("PLAN", dto.getOrderType());
		assertEquals("PRO", dto.getPlanCode());
		assertEquals(3, dto.getPeriodMonths());
		assertEquals(207000, dto.getAmountCop());
		assertEquals("PENDING", dto.getStatus());
		assertEquals("Pago marzo", dto.getNote());
		assertTrue(dto.isHasProof());
	}

	@Test
	void createRejectsInvalidCreditPackProof() {
		User user = user(AccountType.INDEPENDENT);
		CreditPack pack = new CreditPack();
		pack.setId(1L);
		pack.setCredits(3);
		pack.setPriceCop(69000);
		pack.setActive(true);
		when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(user));
		when(packRepository.findById(1L)).thenReturn(Optional.of(pack));
		MultipartFile proof = new MockMultipartFile("file", "pago.txt", "text/plain", new byte[] { 1 });

		BusinessRuleException error = assertThrows(BusinessRuleException.class,
				() -> service.create("ana@test.com", 1L, proof, null));

		assertTrue(error.getMessage().contains("JPG, PNG, WEBP o un PDF"));
		verify(orderRepository, never()).save(any(PaymentOrder.class));
		verify(storage, never()).store(any(), anyString());
	}

	@Test
	void createPlanOrderRejectsAudienceMismatch() {
		User user = user(AccountType.INDEPENDENT);
		Plan agencyPlan = plan("AGENCY_3", 149000, "AGENCY");
		when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(user));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("AGENCY_3")).thenReturn(Optional.of(agencyPlan));
		MultipartFile proof = new MockMultipartFile("file", "pago.png", "image/png", new byte[] { 1 });

		BusinessRuleException error = assertThrows(BusinessRuleException.class,
				() -> service.createPlanOrder("ana@test.com", "AGENCY_3", 1, proof, null));

		assertTrue(error.getMessage().contains("no corresponde"));
		verify(orderRepository, never()).save(any(PaymentOrder.class));
	}

	@Test
	void createPlanOrderRejectsWhenAPlanOrderIsAlreadyPending() {
		User user = user(AccountType.AGENCY);
		Plan plan = plan("AGENCY_3", 149000, "AGENCY");
		when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(user));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("AGENCY_3")).thenReturn(Optional.of(plan));
		when(orderRepository.existsByAccountIdAndOrderTypeAndStatus(10L, "PLAN", "PENDING")).thenReturn(true);
		MultipartFile proof = new MockMultipartFile("file", "pago.png", "image/png", new byte[] { 1 });

		BusinessRuleException error = assertThrows(BusinessRuleException.class,
				() -> service.createPlanOrder("ana@test.com", "AGENCY_3", 1, proof, null));

		assertTrue(error.getMessage().contains("pendiente"));
		verify(orderRepository, never()).save(any(PaymentOrder.class));
	}

	@Test
	void createPlanOrderValidatesProofPresenceTypeAndSize() {
		User user = user(AccountType.INDEPENDENT);
		Plan plan = plan("PRO", 69000, "INDEPENDENT");
		when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(user));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("PRO")).thenReturn(Optional.of(plan));

		assertThrows(BusinessRuleException.class,
				() -> service.createPlanOrder("ana@test.com", "PRO", 1, null, null));
		assertThrows(BusinessRuleException.class,
				() -> service.createPlanOrder("ana@test.com", "PRO", 1,
						new MockMultipartFile("file", "pago.txt", "text/plain", new byte[] { 1 }), null));
		assertThrows(BusinessRuleException.class,
				() -> service.createPlanOrder("ana@test.com", "PRO", 1,
						new MockMultipartFile("file", "pago.png", "image/png", new byte[5 * 1024 * 1024 + 1]), null));
		assertThrows(BusinessRuleException.class,
				() -> service.createPlanOrder("ana@test.com", "PRO", 13,
						new MockMultipartFile("file", "pago.png", "image/png", new byte[] { 1 }), null));
		verify(orderRepository, never()).save(any(PaymentOrder.class));
		verify(storage, never()).store(any(), anyString());
	}

	private static User user(AccountType type) {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setType(type);
		account.setUserName("Ana");
		User user = new User();
		user.setEmail("ana@test.com");
		user.setAccount(account);
		return user;
	}

	private static Plan plan(String code, long priceCop, String audience) {
		Plan plan = new Plan();
		plan.setCode(code);
		plan.setName(code.equals("PRO") ? "Pro" : "Agency 3");
		plan.setPriceCop(priceCop);
		plan.setAudience(audience);
		plan.setActive(true);
		return plan;
	}

	@Test
	void rejectingAnOrderRequiresReasonAndStoresItSeparately() {
		PaymentOrder order = new PaymentOrder();
		order.setId(5L);
		order.setAccountId(10L);
		order.setOrderType("CREDIT_PACK");
		order.setCredits(3);
		order.setStatus("PENDING");
		when(orderRepository.findById(5L)).thenReturn(Optional.of(order));
		when(orderRepository.save(any(PaymentOrder.class))).thenReturn(order);

		org.junit.jupiter.api.Assertions.assertThrows(BusinessRuleException.class,
				() -> service.decide(5L, false, " ", "admin@test.com"));

		service.decide(5L, false, "Comprobante ilegible", "admin@test.com");
		assertEquals("REJECTED", order.getStatus());
		assertEquals("Comprobante ilegible", order.getRejectionReason());
		verify(creditService, never()).credit(any(), any(Integer.class), any(), any());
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
