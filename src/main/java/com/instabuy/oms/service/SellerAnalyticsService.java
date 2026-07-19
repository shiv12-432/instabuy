package com.instabuy.oms.service;

import com.instabuy.oms.dto.SellerAnalyticsResponse;
import com.instabuy.oms.entity.OrderEntity;
import com.instabuy.oms.entity.Product;
import com.instabuy.oms.enums.OrderStatus;
import com.instabuy.oms.repository.OrderRepository;
import com.instabuy.oms.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Computes aggregated sales metrics for a seller: revenue, units sold, order counts by status,
 * platform commission, and a month-by-month sales breakdown.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SellerAnalyticsService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    @Value("${app.seller.commission-rate}")
    private BigDecimal commissionRate;

    /** Builds and returns the full analytics summary for the given seller. */
    public SellerAnalyticsResponse getAnalytics(Long sellerId) {
        log.debug("Computing analytics for seller: {}", sellerId);
        List<Product> products = productRepository.findBySellerId(sellerId);
        Map<Long, Product> productById = products.stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        List<OrderEntity> orders = orderRepository.findBySellerId(sellerId);

        long unitsSold = orders.stream()
                .filter(this::countsAsSale)
                .mapToLong(o -> o.getQuantity() == null ? 0 : o.getQuantity())
                .sum();

        BigDecimal revenue = orders.stream()
                .filter(this::countsAsSale)
                .map(o -> orderTotal(o, productById.get(o.getProductId())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal sellerEarnings = revenue.multiply(BigDecimal.ONE.subtract(commissionRate)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal commission = revenue.multiply(commissionRate).setScale(2, RoundingMode.HALF_UP);

        List<SellerAnalyticsResponse.MonthlySales> monthlySales = orders.stream()
                .filter(this::countsAsSale)
                .collect(Collectors.groupingBy(o -> o.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM"))))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new SellerAnalyticsResponse.MonthlySales(
                        entry.getKey(),
                        entry.getValue().size(),
                        entry.getValue().stream().mapToLong(o -> o.getQuantity() == null ? 0 : o.getQuantity()).sum(),
                        entry.getValue().stream()
                                .map(o -> orderTotal(o, productById.get(o.getProductId())))
                                .reduce(BigDecimal.ZERO, BigDecimal::add)))
                .collect(Collectors.toList());

        return new SellerAnalyticsResponse(
                products.size(),
                orders.size(),
                unitsSold,
                revenue.setScale(2, RoundingMode.HALF_UP),
                countStatus(orders, OrderStatus.PENDING),
                countStatus(orders, OrderStatus.APPROVED),
                countStatus(orders, OrderStatus.DELIVERED),
                sellerEarnings,
                commission,
                monthlySales);
    }

    /** Counts orders matching the given status for the seller. */
    private long countStatus(List<OrderEntity> orders, OrderStatus status) {
        return orders.stream().filter(o -> OrderStatus.normalize(o.getStatus()) == status).count();
    }

    /** Returns true if the order status (APPROVED, SHIPPED, or DELIVERED) counts toward revenue. */
    private boolean countsAsSale(OrderEntity order) {
        OrderStatus status = OrderStatus.normalize(order.getStatus());
        return status == OrderStatus.APPROVED || status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED;
    }

    /** Calculates the discounted total for a single order line. Returns ZERO if product data is missing. */
    private BigDecimal orderTotal(OrderEntity order, Product product) {
        if (product == null || product.getPrice() == null) return BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.valueOf(product.getDiscountPercent() == null ? 0 : product.getDiscountPercent())
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal salePrice = product.getPrice().multiply(BigDecimal.ONE.subtract(discount));
        return salePrice.multiply(BigDecimal.valueOf(order.getQuantity() == null ? 0 : order.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
