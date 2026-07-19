package com.instabuy.oms.controller;

import com.instabuy.oms.dto.SellerAnalyticsResponse;
import com.instabuy.oms.dto.ShipmentPackageRequestDto;
import com.instabuy.oms.dto.OrderResponse;
import com.instabuy.oms.entity.Product;
import com.instabuy.oms.entity.ShipmentPackageRequest;
import com.instabuy.oms.security.AuthPrincipal;
import com.instabuy.oms.security.AuthTokenService;
import com.instabuy.oms.service.OrderService;
import com.instabuy.oms.service.ProductService;
import com.instabuy.oms.service.SellerAnalyticsService;
import com.instabuy.oms.service.ShipmentPackageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller exposing seller-scoped views of products, orders, analytics, and shipment packages.
 */
@Slf4j
@RestController
@RequestMapping("/api/seller")
public class SellerController {

    private final AuthTokenService authService;
    private final ProductService productService;
    private final OrderService orderService;
    private final SellerAnalyticsService sellerAnalyticsService;
    private final ShipmentPackageService shipmentPackageService;

    public SellerController(AuthTokenService authService, ProductService productService, OrderService orderService, SellerAnalyticsService sellerAnalyticsService, ShipmentPackageService shipmentPackageService) {
        this.authService = authService;
        this.productService = productService;
        this.orderService = orderService;
        this.sellerAnalyticsService = sellerAnalyticsService;
        this.shipmentPackageService = shipmentPackageService;
    }

    /** Returns all products belonging to the authenticated seller. */
    @GetMapping("/products")
    public List<Product> products(@RequestHeader("Authorization") String authorization) {
        log.debug("GET /api/seller/products");
        AuthPrincipal seller = authService.requireSeller(authorization);
        return productService.getProductsBySeller(seller.id());
    }

    /** Returns all orders associated with the authenticated seller. */
    @GetMapping("/orders")
    public List<OrderResponse> orders(@RequestHeader("Authorization") String authorization) {
        log.debug("GET /api/seller/orders");
        AuthPrincipal seller = authService.requireSeller(authorization);
        return orderService.getOrdersBySeller(seller.id());
    }

    /** Returns aggregated sales analytics for the authenticated seller. */
    @GetMapping("/analytics")
    public SellerAnalyticsResponse analytics(@RequestHeader("Authorization") String authorization) {
        log.debug("GET /api/seller/analytics");
        AuthPrincipal seller = authService.requireSeller(authorization);
        return sellerAnalyticsService.getAnalytics(seller.id());
    }

    /** Returns all shipment package requests made by the authenticated seller. */
    @GetMapping("/shipment-packages")
    public List<ShipmentPackageRequest> shipmentPackages(@RequestHeader("Authorization") String authorization) {
        log.debug("GET /api/seller/shipment-packages");
        AuthPrincipal seller = authService.requireSeller(authorization);
        return shipmentPackageService.getSellerRequests(seller.id());
    }

    /** Submits a new shipment package request for the authenticated seller. */
    @PostMapping("/shipment-packages")
    public ShipmentPackageRequest requestShipmentPackage(@RequestHeader("Authorization") String authorization, @RequestBody ShipmentPackageRequestDto dto) {
        log.debug("POST /api/seller/shipment-packages - orderLimit: {}", dto.getOrderLimit());
        AuthPrincipal seller = authService.requireSeller(authorization);
        return shipmentPackageService.requestPackage(seller.id(), dto);
    }
}
