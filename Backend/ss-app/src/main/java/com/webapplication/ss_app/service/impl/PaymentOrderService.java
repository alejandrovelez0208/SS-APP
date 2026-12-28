package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;
import com.webapplication.ss_app.dtos.response.PaymentOrderDto;
import com.webapplication.ss_app.dtos.response.VerificationDocumentContent;
import com.webapplication.ss_app.entity.CreditPack;
import com.webapplication.ss_app.entity.PaymentOrder;
import com.webapplication.ss_app.entity.Plan;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.CreditPackRepository;
import com.webapplication.ss_app.repositories.interfaz.PaymentOrderRepository;
import com.webapplication.ss_app.repositories.interfaz.PlanRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;
import com.webapplication.ss_app.service.interfaz.VerificationDocumentStorage;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentOrderService {

	private final UserRepository userRepository;

	private final CreditPackRepository packRepository;

	private final PlanRepository planRepository;

	private final PaymentOrderRepository orderRepository;

	private final VerificationDocumentStorage storage;

	private final CreditService creditService;

	private final SubscriptionService subscriptionService;

	private final ModerationAuditService moderationAuditService;

	private final FunnelService funnelService;

	@Transactional
	public PaymentOrderDto create(String email, Long packId, MultipartFile proof, String note) {
		User user = findUser(email);
		Long accountId = user.getAccount().getIdAccount();

		CreditPack pack = packRepository.findById(packId)
				.filter(CreditPack::isActive)
				.orElseThrow(() -> new ResourceNotFoundException("Credit pack not found: " + packId));

		if (proof == null || proof.isEmpty()) {
			throw new BusinessRuleException("Payment proof is required");
		}

		PaymentOrder order = new PaymentOrder();
		order.setAccountId(accountId);
		order.setPackId(pack.getId());
		order.setOrderType("CREDIT_PACK");
		order.setCredits(pack.getCredits());
		order.setAmountCop(pack.getPriceCop());
		order.setStatus("PENDING");
		order.setMethod("TRANSFER");
		order.setNote(note == null || note.isBlank() ? null : note.trim());
		order.setProofStorageKey(storage.store(proof, "payment-" + accountId));
		orderRepository.save(order);

		moderationAuditService.record(email, "PAYMENT_ORDER_CREATED", "PAYMENT", String.valueOf(order.getId()),
				"CREDIT_PACK " + pack.getCredits() + " credits");

		return toDto(order, email);
	}

	@Transactional
	public PaymentOrderDto createPlanOrder(String email, String planCode, int periodMonths, MultipartFile proof,
			String note) {
		User user = findUser(email);
		Long accountId = user.getAccount().getIdAccount();
		if (periodMonths < 1 || periodMonths > 12) {
			throw new BusinessRuleException("El periodo del plan debe estar entre 1 y 12 meses");
		}
		Plan plan = planRepository.findByCodeIgnoreCaseAndActiveTrue(planCode == null ? "" : planCode.trim())
				.orElseThrow(() -> new ResourceNotFoundException("Plan no encontrado: " + planCode));
		if (proof == null || proof.isEmpty()) {
			throw new BusinessRuleException("El comprobante de pago es obligatorio");
		}
		PaymentOrder order = new PaymentOrder();
		order.setAccountId(accountId);
		order.setOrderType("PLAN");
		order.setPlanCode(plan.getCode());
		order.setPeriodMonths(periodMonths);
		order.setCredits(0);
		order.setAmountCop(plan.getPriceCop() * periodMonths);
		order.setStatus("PENDING");
		order.setMethod("TRANSFER");
		order.setNote(note == null || note.isBlank() ? null : note.trim());
		order.setProofStorageKey(storage.store(proof, "payment-" + accountId));
		orderRepository.save(order);

		moderationAuditService.record(email, "PAYMENT_ORDER_CREATED", "PAYMENT", String.valueOf(order.getId()),
				"PLAN " + plan.getCode() + " x" + periodMonths);
		return toDto(order, email);
	}

	@Transactional(readOnly = true)
	public List<PaymentOrderDto> myOrders(String email) {
		User user = findUser(email);
		return orderRepository.findByAccountIdOrderByCreatedAtDesc(user.getAccount().getIdAccount()).stream()
				.map(order -> toDto(order, email))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<PaymentOrderDto> listAdmin(String status) {
		List<PaymentOrder> orders = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)
				? orderRepository.findAllByOrderByCreatedAtDesc()
				: orderRepository.findByStatusOrderByCreatedAtAsc(status.toUpperCase());
		return orders.stream().map(this::toDtoAdmin).toList();
	}

	@Transactional
	public PaymentOrderDto decide(Long id, boolean approved, String note, String actor) {
		PaymentOrder order = orderRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Payment order not found: " + id));

		if (!"PENDING".equals(order.getStatus())) {
			throw new BusinessRuleException("Esta orden ya fue resuelta");
		}
		if (!approved && (note == null || note.isBlank())) {
			throw new BusinessRuleException("El motivo de rechazo es obligatorio");
		}

		order.setStatus(approved ? "APPROVED" : "REJECTED");
		order.setReviewedAt(Instant.now());
		order.setReviewedBy(actor);
		if (!approved) {
			order.setRejectionReason(note.trim());
		}

		if (approved) {
			if ("PLAN".equals(order.getOrderType())) {
				PlanCode planCode = PlanCode.valueOf(order.getPlanCode());
				int months = Math.max(1, order.getPeriodMonths());
				Instant endsAt = Instant.now().plus(30L * months, ChronoUnit.DAYS);
				subscriptionService.assignPlan(order.getAccountId(), planCode, SubscriptionStatus.ACTIVE, endsAt);
			} else {
				creditService.credit(order.getAccountId(), order.getCredits(), "PURCHASE",
						"order:" + order.getId());
			}
			funnelService.recordOnce(FunnelService.PAID, order.getAccountId(), null);
		}

		orderRepository.save(order);
		String detail = "PLAN".equals(order.getOrderType())
				? "PLAN " + order.getPlanCode() + " x" + order.getPeriodMonths()
				: order.getCredits() + " credits";
		moderationAuditService.record(actor,
				approved ? "PAYMENT_ORDER_APPROVED" : "PAYMENT_ORDER_REJECTED",
				"PAYMENT", String.valueOf(id), detail + (approved ? "" : " - " + order.getRejectionReason()));

		return toDtoAdmin(order);
	}

	@Transactional(readOnly = true)
	public VerificationDocumentContent proof(Long id) {
		PaymentOrder order = orderRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Payment order not found: " + id));
		if (order.getProofStorageKey() == null) {
			throw new ResourceNotFoundException("This order has no proof");
		}
		return new VerificationDocumentContent(storage.read(order.getProofStorageKey()),
				contentType(storage.read(order.getProofStorageKey())));
	}

	private String contentType(byte[] bytes) {
		if (bytes == null || bytes.length < 4) {
			return "image/jpeg";
		}
		if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
			return "image/png";
		}
		if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[8] == 'W' && bytes[9] == 'E') {
			return "image/webp";
		}
		return "image/jpeg";
	}

	private PaymentOrderDto toDto(PaymentOrder order, String email) {
		return base(order).accountEmail(email).build();
	}

	private PaymentOrderDto toDtoAdmin(PaymentOrder order) {
		String email = userRepository.findByAccount_IdAccount(order.getAccountId())
				.map(User::getEmail).orElse(null);
		return base(order).accountEmail(email).build();
	}

	private PaymentOrderDto.PaymentOrderDtoBuilder base(PaymentOrder order) {
		return PaymentOrderDto.builder()
				.id(order.getId())
				.accountId(order.getAccountId())
				.credits(order.getCredits())
				.amountCop(order.getAmountCop())
				.status(order.getStatus())
				.method(order.getMethod())
				.note(order.getNote())
				.orderType(order.getOrderType())
				.planCode(order.getPlanCode())
				.periodMonths(order.getPeriodMonths())
				.rejectionReason(order.getRejectionReason())
				.createdAt(order.getCreatedAt())
				.reviewedAt(order.getReviewedAt())
				.reviewedBy(order.getReviewedBy())
				.hasProof(order.getProofStorageKey() != null);
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}
}
