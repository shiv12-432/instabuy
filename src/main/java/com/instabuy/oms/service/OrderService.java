package com.instabuy.oms.service;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.dto.OrderRequest;
import com.instabuy.oms.dto.OrderResponse;
import com.instabuy.oms.entity.OrderEntity;
import com.instabuy.oms.entity.Product;
import com.instabuy.oms.enums.OrderStatus;
import com.instabuy.oms.enums.PaymentStatus;
import com.instabuy.oms.mapper.OrderMapper;
import com.instabuy.oms.repository.OrderRepository;
import com.instabuy.oms.repository.PaymentRepository;
import com.instabuy.oms.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Manages the full order lifecycle: creation with stock deduction, status transitions
 * (PENDING → APPROVED → SHIPPED → DELIVERED), cancellation with stock rollback, and restoration.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final OrderMapper orderMapper;

    @Value("${app.order.delivery-start-days}")
    private int deliveryStartDays;

    @Value("${app.order.delivery-end-days}")
    private int deliveryEndDays;

    /** Maps an OrderEntity to an OrderResponse DTO, including product details and delivery window. */
    public OrderResponse toResponse(OrderEntity order) {
        OrderResponse r = new OrderResponse();
        r.setId(order.getId());
        r.setCustomerName(order.getCustomerName());
        r.setQuantity(order.getQuantity());
        r.setStatus(OrderStatus.normalize(order.getStatus()));
        r.setCreatedAt(order.getCreatedAt());
        if (order.getCreatedAt() != null) {
            r.setExpectedDeliveryStart(order.getCreatedAt().plusDays(deliveryStartDays));
            r.setExpectedDeliveryEnd(order.getCreatedAt().plusDays(deliveryEndDays));
        }
        productRepository.findById(order.getProductId()).ifPresent(r::setProduct);
        return r;
    }

    /** Returns all orders in the system. */
    public List<OrderResponse> getAllOrders() {
        log.debug("Fetching all orders");
        return orderRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Returns orders matching the given customer name (case-insensitive). */
    public List<OrderResponse> getOrdersByCustomerName(String customerName) {
        log.debug("Fetching orders for customer: {}", customerName);
        return orderRepository.findByCustomerNameIgnoreCase(customerName).stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Returns all orders associated with the given seller. */
    public List<OrderResponse> getOrdersBySeller(Long sellerId) {
        log.debug("Fetching orders for seller: {}", sellerId);
        return orderRepository.findBySellerId(sellerId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Fetches an order by ID or throws if not found. */
    public OrderEntity getOrderById(Long id) {
        log.debug("Fetching order by id: {}", id);
        return orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(AppConstants.ORDER_NOT_FOUND + id));
    }

    /** Creates a new PENDING order after validating and deducting stock. */
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        log.info("Creating order for customer: {}, product: {}", request.getCustomerName(), request.getProductId());
        Product product = productService.getProductById(request.getProductId());
        productService.reduceStock(request.getProductId(), request.getQuantity());
        OrderEntity order = orderMapper.toEntity(request);
        order.setSellerId(product.getSellerId());
        order.setStatus(OrderStatus.PENDING);
        OrderEntity saved = orderRepository.save(order);
        log.info("Order created with id: {}", saved.getId());
        return toResponse(saved);
    }

    /** Moves a PENDING order to APPROVED status. */
    @Transactional
    public OrderResponse acceptOrder(Long orderId) {
        log.info("Accepting order: {}", orderId);
        OrderEntity order = getOrderById(orderId);
        if (OrderStatus.normalize(order.getStatus()) != OrderStatus.PENDING)
            throw new IllegalStateException(AppConstants.ONLY_PENDING_CAN_BE_APPROVED);
        order.setStatus(OrderStatus.APPROVED);
        log.info("Order {} accepted successfully", orderId);
        return toResponse(orderRepository.save(order));
    }

    /** Verifies seller ownership then delegates to acceptOrder. */
    @Transactional
    public OrderResponse approveSellerOrder(Long orderId, Long sellerId) {
        ensureSellerOrder(orderId, sellerId);
        return acceptOrder(orderId);
    }

    /** Moves an APPROVED order to SHIPPED status. */
    @Transactional
    public OrderResponse shipOrder(Long orderId) {
        log.info("Shipping order: {}", orderId);
        OrderEntity order = getOrderById(orderId);
        if (OrderStatus.normalize(order.getStatus()) != OrderStatus.APPROVED)
            throw new IllegalStateException(AppConstants.ONLY_APPROVED_CAN_BE_SHIPPED);
        order.setStatus(OrderStatus.SHIPPED);
        log.info("Order {} marked as shipped", orderId);
        return toResponse(orderRepository.save(order));
    }

    /** Moves a SHIPPED order to DELIVERED status. */
    @Transactional
    public OrderResponse deliverOrder(Long orderId) {
        log.info("Delivering order: {}", orderId);
        OrderEntity order = getOrderById(orderId);
        if (OrderStatus.normalize(order.getStatus()) != OrderStatus.SHIPPED)
            throw new IllegalStateException(AppConstants.ONLY_SHIPPED_CAN_BE_DELIVERED);
        order.setStatus(OrderStatus.DELIVERED);
        return toResponse(orderRepository.save(order));
    }

    /** Cancels a PENDING or APPROVED order, restoring stock and refunding any associated payment. */
    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        log.info("Cancelling order: {}", orderId);
        OrderEntity order = getOrderById(orderId);
        OrderStatus status = OrderStatus.normalize(order.getStatus());
        if (status != OrderStatus.PENDING && status != OrderStatus.APPROVED)
            throw new IllegalStateException(AppConstants.ONLY_PLACED_ORDERS_CANCELLED);
        productService.restoreStock(order.getProductId(), order.getQuantity());
        if (order.getPaymentId() != null) {
            paymentRepository.findById(order.getPaymentId()).ifPresent(payment -> {
                payment.setStatus(PaymentStatus.REFUNDED);
                paymentRepository.save(payment);
                log.info("Payment {} marked as REFUNDED for cancelled order {}", payment.getId(), orderId);
            });
        }
        order.setStatus(OrderStatus.DECLINED);
        log.info("Order {} cancelled successfully", orderId);
        return toResponse(orderRepository.save(order));
    }

    /** Verifies seller ownership then delegates to cancelOrder. */
    @Transactional
    public OrderResponse declineSellerOrder(Long orderId, Long sellerId) {
        ensureSellerOrder(orderId, sellerId);
        return cancelOrder(orderId);
    }

    /** Restores a DECLINED order to PENDING, re-deducting stock. */
    @Transactional
    public OrderResponse restoreOrder(Long orderId) {
        log.info("Restoring cancelled order: {}", orderId);
        OrderEntity order = getOrderById(orderId);
        if (OrderStatus.normalize(order.getStatus()) != OrderStatus.DECLINED)
            throw new IllegalStateException(AppConstants.ONLY_DECLINED_CAN_BE_RESTORED);
        productService.reduceStock(order.getProductId(), order.getQuantity());
        order.setStatus(OrderStatus.PENDING);
        log.info("Order {} restored to PENDING", orderId);
        return toResponse(orderRepository.save(order));
    }

    /** Allows a seller to transition their order to APPROVED or SHIPPED within permitted rules. */
    @Transactional
    public OrderResponse updateSellerOrderStatus(Long orderId, Long sellerId, OrderStatus requestedStatus) {
        OrderEntity order = ensureSellerOrder(orderId, sellerId);
        OrderStatus status = OrderStatus.normalize(requestedStatus);

        if (status == OrderStatus.APPROVED) return acceptOrder(orderId);
        if (status == OrderStatus.DECLINED || status == OrderStatus.DELIVERED) {
            throw new IllegalArgumentException(AppConstants.SELLER_STATUS_INVALID);
        }
        if (status == OrderStatus.SHIPPED) {
            OrderStatus current = OrderStatus.normalize(order.getStatus());
            if (status == OrderStatus.SHIPPED && current != OrderStatus.APPROVED)
                throw new IllegalStateException(AppConstants.ONLY_APPROVED_CAN_BE_SHIPPED);
            order.setStatus(status);
            return toResponse(orderRepository.save(order));
        }

        throw new IllegalArgumentException(AppConstants.UNSUPPORTED_SELLER_STATUS);
    }

    /** Loads the order and throws if it does not belong to the given seller. */
    private OrderEntity ensureSellerOrder(Long orderId, Long sellerId) {
        OrderEntity order = getOrderById(orderId);
        if (!Objects.equals(order.getSellerId(), sellerId)) {
            throw new IllegalArgumentException(AppConstants.ORDER_NOT_BELONGS_TO_SELLER);
        }
        return order;
    }
}
