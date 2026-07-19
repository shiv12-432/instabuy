package com.instabuy.oms.service;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.dto.PaymentRequest;
import com.instabuy.oms.dto.PaymentResponse;
import com.instabuy.oms.entity.OrderEntity;
import com.instabuy.oms.entity.Payment;
import com.instabuy.oms.enums.PaymentStatus;
import com.instabuy.oms.mapper.PaymentMapper;
import com.instabuy.oms.repository.OrderRepository;
import com.instabuy.oms.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Handles payment processing: persists a payment record, creates all cart-item orders,
 * and rolls the payment status to SUCCESS or FAILED based on the outcome.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final PaymentMapper paymentMapper;

    @Value("${app.payment.default-gateway}")
    private String defaultGateway;

    /**
     * Processes a payment for all items in the request.
     * Creates one order per item and marks the payment SUCCESS on completion, FAILED on any error.
     * The entire operation is atomic — if any order creation fails, all changes are rolled back.
     */
    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment for customer: {}", request.getCustomerName());

        Payment payment = paymentMapper.toEntity(request);
        payment.setAmount(request.getAmount() != null ? request.getAmount() : 0.0);
        payment.setGateway(request.getGateway() != null ? request.getGateway() : defaultGateway);
        payment.setStatus(PaymentStatus.PENDING);
        payment = paymentRepository.save(payment);
        final Long paymentId = payment.getId();

        try {
            request.getItems().forEach(item -> {
                item.setCustomerName(request.getCustomerName());
                Long orderId = orderService.createOrder(item).getId();
                OrderEntity order = orderService.getOrderById(orderId);
                order.setPaymentId(paymentId);
                orderRepository.save(order);
            });
            payment.setStatus(PaymentStatus.SUCCESS);
            paymentRepository.save(payment);
            log.info("Payment {} succeeded", paymentId);
            return new PaymentResponse(true, "Payment successful; orders created: " + request.getItems().size(), paymentId);
        } catch (Exception e) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            log.error("Payment {} failed: {}", paymentId, e.getMessage(), e);
            return new PaymentResponse(false, "Payment failed: " + e.getMessage(), paymentId);
        }
    }

    /** Returns all payment records. */
    public List<Payment> getAllPayments() { return paymentRepository.findAll(); }

    /** Returns a payment by ID or throws if not found. */
    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(AppConstants.PAYMENT_NOT_FOUND + id));
    }
}
