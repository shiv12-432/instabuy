package com.instabuy.oms.controller;

import com.instabuy.oms.entity.ShipmentPackageRequest;
import com.instabuy.oms.enums.ShipmentPackageStatus;
import com.instabuy.oms.security.AuthTokenService;
import com.instabuy.oms.service.ShipmentPackageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin-only REST controller for managing seller shipment package requests.
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/shipment-packages")
public class ShipmentPackageController {

    private final AuthTokenService authService;
    private final ShipmentPackageService shipmentPackageService;

    public ShipmentPackageController(AuthTokenService authService, ShipmentPackageService shipmentPackageService) {
        this.authService = authService;
        this.shipmentPackageService = shipmentPackageService;
    }

    /** Returns all shipment package requests across all sellers. */
    @GetMapping
    public List<ShipmentPackageRequest> list(@RequestHeader("Authorization") String authorization) {
        log.debug("GET /api/admin/shipment-packages");
        authService.requireAdmin(authorization);
        return shipmentPackageService.getAllRequests();
    }

    /** Approves or rejects a specific shipment package request. */
    @PutMapping("/{id}/status")
    public ShipmentPackageRequest updateStatus(@PathVariable Long id, @RequestParam ShipmentPackageStatus status, @RequestHeader("Authorization") String authorization) {
        log.debug("PUT /api/admin/shipment-packages/{}/status - status: {}", id, status);
        authService.requireAdmin(authorization);
        return shipmentPackageService.updateRequestStatus(id, status);
    }
}
