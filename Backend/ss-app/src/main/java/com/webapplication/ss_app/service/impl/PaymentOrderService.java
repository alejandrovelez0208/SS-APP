package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.response.PaymentOrderDto;
import com.webapplication.ss_app.dtos.response.VerificationDocumentContent;
import com.webapplication.ss_app.entity.CreditPack;
import com.webapplication.ss_app.entity.PaymentOrder;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.CreditPackRepository;
import com.webapplication.ss_app.repositories.interfaz.PaymentOrderRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.VerificationDocumentStorage;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentOrderService {

	private final UserRepository userRepository;

	private final CreditPackRepository packRepository;

	private final PaymentOrderRepository orderRepository;

	private final VerificationDocumentStorage storage;

	private final CreditService creditService;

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
		order.setCredits(pack.getCredits());
		order.setAmountCop(pack.getPriceCop());
		order.setStatus("PENDING");
		order.setMethod("TRANSFER");
		order.setNote(note == null || note.isBlank() ? null : note.trim());
		order.setProofStorageKey(storage.store(proof, "payment-" + accountId));
		orderRepository.save(order);

		moderationAuditService.record(email, "PAYMENT_ORDER_CREATED", "PAYMENT", String.valueOf(order.getId()),
				pack.getCredits() + " credits");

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
			throw new BusinessRuleException("This order is already resolved");
		}

		order.setStatus(approved ? "APPROVED" : "REJECTED");
		order.setReviewedAt(Instant.now());
		order.setReviewedBy(actor);
		order.setNote(note == null || note.isBlank() ? order.getNote() : note.trim());

		if (approved) {
			creditService.credit(order.getAccountId(), order.getCredits(), "PURCHASE", "order:" + order.getId());
			funnelService.recordOnce(FunnelService.PAID, order.getAccountId(), null);
		}

		orderRepository.save(order);
		moderationAuditService.record(actor, approved ? "PAYMENT_ORDER_APPROVED" : "PAYMENT_ORDER_REJECTED",
				"PAYMENT", String.valueOf(id), order.getCredits() + " credits");

		return toDtoAdmin(order);
	}

	@Transactional(readOnly = true)
	public VerificationDocumentContent proof(Long id) {
		PaymentOrder order = orderRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Payment order not found: " + id));
		if (order.getProofStorageKey() == null) {
			throw new ResourceNotFoundException("This order has no proof");
		}
		return new VerificationDocumentContent(storage.read(order.getProofStorageKey()), "image/jpeg");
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
