/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: VehicleModelController.java - RBAC-guarded VehicleModel catalog & compatible parts endpoints (US-08, US-09)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.dto.VehicleModelRequest;
import com.adu.cse305.inventory.dto.VehicleModelResponse;
import com.adu.cse305.inventory.service.VehicleModelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes /api/vehicle-models enforcing Assignment #2 RBAC permissions (Page 6):
 * - Read & Fitment Search: all 4 roles (WAREHOUSE_MANAGER, WAREHOUSE_CLERK, PARTS_SPECIALIST, PROCUREMENT_OFFICER)
 * - Create, Update, Delete: PARTS_SPECIALIST only
 */
@RestController
@RequestMapping("/api/vehicle-models")
@Tag(name = "VehicleModels", description = "US-08 & US-09 VehicleModel catalog and M:N compatible part lookup")
public class VehicleModelController {

    private final VehicleModelService vehicleModelService;

    public VehicleModelController(VehicleModelService vehicleModelService) {
        this.vehicleModelService = vehicleModelService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "List or search VehicleModel records by make, modelName, or productionYear")
    public ResponseEntity<List<VehicleModelResponse>> listVehicles(
            @RequestParam(name = "q", required = false) String query) {
        return ResponseEntity.ok(vehicleModelService.listVehicleModels(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Retrieve a VehicleModel by ID")
    public ResponseEntity<VehicleModelResponse> getVehicle(@PathVariable Long id) {
        return ResponseEntity.ok(vehicleModelService.getVehicleModelById(id));
    }

    @GetMapping("/{id}/compatible-parts")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Query compatible SpareParts with live stockQuantity and shelfCode for a VehicleModel (US-09)")
    public ResponseEntity<List<SparePartResponse>> listCompatibleParts(@PathVariable Long id) {
        return ResponseEntity.ok(vehicleModelService.listCompatiblePartsForVehicle(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('PARTS_SPECIALIST')")
    @Operation(summary = "Register a new VehicleModel (Parts Specialist only; HTTP 409 on normalized duplicate)")
    public ResponseEntity<VehicleModelResponse> createVehicle(@Valid @RequestBody VehicleModelRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicleModelService.createVehicleModel(payload));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PARTS_SPECIALIST')")
    @Operation(summary = "Update an existing VehicleModel (Parts Specialist only; HTTP 409 on normalized duplicate)")
    public ResponseEntity<VehicleModelResponse> updateVehicle(
            @PathVariable Long id,
            @Valid @RequestBody VehicleModelRequest payload) {
        return ResponseEntity.ok(vehicleModelService.updateVehicleModel(id, payload));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('PARTS_SPECIALIST')")
    @Operation(summary = "Delete a VehicleModel record (Parts Specialist only)")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Long id) {
        vehicleModelService.deleteVehicleModel(id);
        return ResponseEntity.noContent().build();
    }
}
