package com.instabuy.oms.controller;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.dto.OrderRequest;
import com.instabuy.oms.dto.OrderResponse;
import com.instabuy.oms.entity.OrderEntity;
import com.instabuy.oms.enums.OrderStatus;
import com.instabuy.oms.repository.UserRepository;
import com.instabuy.oms.security.AuthPrincipal;
import com.instabuy.oms.security.AuthTokenService;
import com.instabuy.oms.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for order lifecycle operations: listing, creation, status transitions, and cancellation.
 * Access control is enforced per endpoint based on the caller's role (ADMIN, SELLER, CUSTOMER).
 */
@Slf4j
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final AuthTokenService authService;
    private final UserRepository userRepository;

    public OrderController(OrderService orderService, AuthTokenService authService, UserRepository userRepository) {
        this.orderService = orderService;
        this.authService = authService;
        this.userRepository = userRepository;
    }

    /** Returns orders filtered by customer name, or all orders for admins/sellers. */
    @GetMapping
    public List<OrderResponse> listOrders(@RequestParam(required = false) String customerName, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("GET /api/orders - customerName: {}", customerName);
        if (customerName != null && !customerName.isBlank())
            return orderService.getOrdersByCustomerName(customerName);
        AuthPrincipal principal = authService.requirePrincipal(authorization);
        if (principal.isSeller()) return orderService.getOrdersBySeller(principal.id());
        if (principal.isAdmin()) return orderService.getAllOrders();
        throw new IllegalArgumentException(AppConstants.ADMIN_OR_SELLER_REQUIRED);
    }

    /** Fetches a single order by its ID. */
    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable Long id) {
        log.debug("GET /api/orders/{}", id);
        return orderService.toResponse(orderService.getOrderById(id));
    }

    /** Creates a new order, validating stock availability in the process. */
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Validated @RequestBody OrderRequest request) {
        log.debug("POST /api/orders - customer: {}", request.getCustomerName());
        return ResponseEntity.ok(orderService.createOrder(request));
    }

    /** Allows a seller to accept (approve) a pending order belonging to them. */
    @PutMapping("/{id}/accept")
    public OrderResponse acceptOrder(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("PUT /api/orders/{}/accept", id);
        AuthPrincipal seller = authService.requireSeller(authorization);
        return orderService.approveSellerOrder(id, seller.id());
    }

    /** Admin-only: marks an approved order as shipped. */
    @PutMapping("/{id}/ship")
    public OrderResponse shipOrder(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("PUT /api/orders/{}/ship", id);
        authService.requireAdmin(authorization);
        return orderService.shipOrder(id);
    }

    /** Admin-only: marks a shipped order as delivered. */
    @PutMapping("/{id}/deliver")
    public OrderResponse deliverOrder(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("PUT /api/orders/{}/deliver", id);
        authService.requireAdmin(authorization);
        return orderService.deliverOrder(id);
    }

    /** Allows a seller to update the status of their own order within permitted transitions. */
    @PutMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @RequestParam OrderStatus status, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("PUT /api/orders/{}/status - status: {}", id, status);
        AuthPrincipal seller = authService.requireSeller(authorization);
        return orderService.updateSellerOrderStatus(id, seller.id(), status);
    }

    /** Admin-only: restores a declined order back to PENDING and re-deducts stock. */
    @PutMapping("/{id}/restore")
    public OrderResponse restoreOrder(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("PUT /api/orders/{}/restore", id);
        authService.requireAdmin(authorization);
        return orderService.restoreOrder(id);
    }

    /** Cancels an order; admins can cancel any order, sellers decline their own, customers cancel only their pending orders. */
    @PostMapping("/{id}/cancel")
    public OrderResponse cancelOrder(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("POST /api/orders/{}/cancel", id);
        AuthPrincipal principal = authService.requirePrincipal(authorization);
        if (principal.isAdmin()) return orderService.cancelOrder(id);
        if (principal.isSeller()) return orderService.declineSellerOrder(id, principal.id());
        // regular user — look up their name and verify order ownership
        String customerName = userRepository.findByEmail(principal.email())
                .orElseThrow(() -> new IllegalArgumentException(AppConstants.USER_NOT_FOUND))
                .getName();
        OrderEntity order = orderService.getOrderById(id);
        if (!order.getCustomerName().equalsIgnoreCase(customerName))
            throw new IllegalArgumentException(AppConstants.CANCEL_OWN_ORDERS_ONLY);
        if (OrderStatus.normalize(order.getStatus()) != OrderStatus.PENDING)
            throw new IllegalStateException(AppConstants.CANCEL_PENDING_ONLY);
        return orderService.cancelOrder(id);
    }
}
