/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: LowStockAlertController.java - RBAC-guarded real-time Low-Stock Alert Watchlist endpoint (US-06 / TSK-203)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.LowStockAlertResponse;
import com.adu.cse305.inventory.service.LowStockAlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes GET /api/low-stock-alerts for Warehouse Manager and Procurement Officer (Assignment #2 RBAC Matrix).
 */
@RestController
@RequestMapping("/api/low-stock-alerts")
@Tag(name = "LowStockAlerts", description = "US-06 Real-time minimumStockLevel watchlist sorted by shortage severity")
public class LowStockAlertController {

    private final LowStockAlertService lowStockAlertService;

    public LowStockAlertController(LowStockAlertService lowStockAlertService) {
        this.lowStockAlertService = lowStockAlertService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','PROCUREMENT_OFFICER')")
    @Operation(summary = "List SparePart items where stockQuantity <= minimumStockLevel sorted by shortage severity")
    public ResponseEntity<List<LowStockAlertResponse>> getWatchlist() {
        return ResponseEntity.ok(lowStockAlertService.getLowStockWatchlist());
    }
}
