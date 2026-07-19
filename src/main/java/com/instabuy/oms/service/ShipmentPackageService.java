package com.instabuy.oms.service;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.dto.ShipmentPackageRequestDto;
import com.instabuy.oms.entity.ShipmentPackageRequest;
import com.instabuy.oms.enums.ShipmentPackageStatus;
import com.instabuy.oms.repository.ShipmentPackageRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Manages seller shipment package requests with fixed pricing tiers (10 / 25 / 50 orders).
 * Admins approve or reject requests; sellers submit and track them.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentPackageService {

    private final ShipmentPackageRequestRepository repository;

    @Value("${app.shipment.price.10}")
    private BigDecimal price10;

    @Value("${app.shipment.price.25}")
    private BigDecimal price25;

    @Value("${app.shipment.price.50}")
    private BigDecimal price50;

    @Value("${app.shipment.default-package-suffix}")
    private String defaultPackageSuffix;

    private Map<Integer, BigDecimal> packagePrices() {
        return Map.of(10, price10, 25, price25, 50, price50);
    }

    /** Returns all package requests submitted by the given seller. */
    public List<ShipmentPackageRequest> getSellerRequests(Long sellerId) {
        log.debug("Fetching shipment requests for seller: {}", sellerId);
        return repository.findBySellerId(sellerId);
    }

    /** Returns all shipment package requests across all sellers. */
    public List<ShipmentPackageRequest> getAllRequests() {
        log.debug("Fetching all shipment package requests");
        return repository.findAll();
    }

    /** Creates a new shipment package request for the seller using the pricing tier matching the order limit. */
    @Transactional
    public ShipmentPackageRequest requestPackage(Long sellerId, ShipmentPackageRequestDto dto) {
        log.info("Seller {} requesting shipment package with order limit: {}", sellerId, dto.getOrderLimit());
        Integer orderLimit = dto.getOrderLimit();
        BigDecimal price = packagePrices().get(orderLimit);
        if (price == null) throw new IllegalArgumentException(AppConstants.INVALID_SHIPMENT_PACKAGE);

        ShipmentPackageRequest request = new ShipmentPackageRequest();
        request.setSellerId(sellerId);
        request.setOrderLimit(orderLimit);
        request.setPrice(price);
        request.setPackageName(dto.getPackageName() == null || dto.getPackageName().isBlank()
                ? orderLimit + defaultPackageSuffix
                : dto.getPackageName());
        request.setStatus(ShipmentPackageStatus.REQUESTED);
        return repository.save(request);
    }

    /** Updates the status of a package request to APPROVED or REJECTED; records the review timestamp. */
    @Transactional
    public ShipmentPackageRequest updateRequestStatus(Long id, ShipmentPackageStatus status) {
        log.info("Updating shipment package request {} to status: {}", id, status);
        ShipmentPackageRequest request = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(AppConstants.SHIPMENT_PACKAGE_NOT_FOUND + id));
        if (status != ShipmentPackageStatus.APPROVED && status != ShipmentPackageStatus.REJECTED) {
            throw new IllegalArgumentException(AppConstants.ADMIN_APPROVE_REJECT_ONLY);
        }
        request.setStatus(status);
        request.setReviewedAt(LocalDateTime.now());
        return repository.save(request);
    }
}
