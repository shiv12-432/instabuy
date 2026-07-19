package com.instabuy.oms.controller;

import com.instabuy.oms.dto.PaymentRequest;
import com.instabuy.oms.dto.PaymentResponse;
import com.instabuy.oms.entity.Payment;
import com.instabuy.oms.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for payment processing and retrieval.
 */
@Slf4j
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Processes a payment and creates the associated orders. */
    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(@RequestBody PaymentRequest request) {
        log.debug("POST /api/payments - customer: {}, amount: {}", request.getCustomerName(), request.getAmount());
        return ResponseEntity.ok(paymentService.processPayment(request));
    }

    /** Returns all payment records. */
    @GetMapping
    public List<Payment> getAllPayments() {
        log.debug("GET /api/payments");
        return paymentService.getAllPayments();
    }

    /** Returns a single payment by ID. */
    @GetMapping("/{id}")
    public Payment getPayment(@PathVariable Long id) {
        log.debug("GET /api/payments/{}", id);
        return paymentService.getPaymentById(id);
    }
}
