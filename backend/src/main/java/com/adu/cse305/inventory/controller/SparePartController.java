/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartController.java - RBAC-guarded SparePart catalog, M:N fitment/sourcing links, and US-12 relocation
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.PartRelocationRequest;
import com.adu.cse305.inventory.dto.PartRelocationResponse;
import com.adu.cse305.inventory.dto.SparePartRequest;
import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.dto.SupplierResponse;
import com.adu.cse305.inventory.dto.VehicleModelResponse;
import com.adu.cse305.inventory.service.SparePartService;
import com.adu.cse305.inventory.service.SupplierService;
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
 * Exposes /api/spare-parts enforcing Assignment #2 RBAC permissions (Page 6):
 * - Read & Search: all 4 roles
 * - Create & Update: WAREHOUSE_MANAGER and WAREHOUSE_CLERK
 * - Delete & Relocate (US-12): WAREHOUSE_MANAGER only
 * - Fitment M:N links (US-09): PARTS_SPECIALIST
 * - Supplier M:N links (US-11): PROCUREMENT_OFFICER
 */
@RestController
@RequestMapping("/api/spare-parts")
@Tag(name = "SpareParts", description = "US-04, US-09, US-11, US-12 SparePart catalog, fitment, sourcing, and relocation")
public class SparePartController {

    private final SparePartService sparePartService;
    private final VehicleModelService vehicleModelService;
    private final SupplierService supplierService;

    public SparePartController(
            SparePartService sparePartService,
            VehicleModelService vehicleModelService,
            SupplierService supplierService) {
        this.sparePartService = sparePartService;
        this.vehicleModelService = vehicleModelService;
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Search SparePart catalog by partNumber/name/brand keyword and optional categoryId")
    public ResponseEntity<List<SparePartResponse>> searchParts(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return ResponseEntity.ok(sparePartService.searchCatalog(query, categoryId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Retrieve a SparePart with its assigned Category and Shelf by ID")
    public ResponseEntity<SparePartResponse> findPart(@PathVariable Long id) {
        return ResponseEntity.ok(sparePartService.getSparePartById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Register a new SparePart (HTTP 409 on duplicate partNumber, HTTP 422 on shelf overflow)")
    public ResponseEntity<SparePartResponse> registerPart(@Valid @RequestBody SparePartRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sparePartService.registerSparePart(payload));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Update an existing SparePart and validate target Shelf capacity (HTTP 422 on overflow)")
    public ResponseEntity<SparePartResponse> updatePart(
            @PathVariable Long id,
            @Valid @RequestBody SparePartRequest payload) {
        return ResponseEntity.ok(sparePartService.updateSparePart(id, payload));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @Operation(summary = "Delete a SparePart record (Warehouse Manager only)")
    public ResponseEntity<Void> removePart(@PathVariable Long id) {
        sparePartService.deleteSparePart(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== US-12: Capacity-Guarded Shelf Relocation ====================
    @PostMapping("/{id}/relocate")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @Operation(summary = "Relocate a SparePart to another Shelf (Warehouse Manager only; HTTP 422 on overflow)")
    public ResponseEntity<PartRelocationResponse> relocatePart(
            @PathVariable Long id,
            @Valid @RequestBody PartRelocationRequest payload) {
        return ResponseEntity.ok(sparePartService.relocateSparePart(id, payload));
    }

    // ==================== US-09: SparePart <-> VehicleModel Fitment Matrix ====================
    @GetMapping("/{id}/compatible-vehicles")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "List compatible VehicleModels linked to a SparePart (US-09)")
    public ResponseEntity<List<VehicleModelResponse>> listCompatibleVehicles(@PathVariable Long id) {
        return ResponseEntity.ok(vehicleModelService.listCompatibleVehiclesForPart(id));
    }

    @PostMapping("/{id}/compatible-vehicles/{vehicleId}")
    @PreAuthorize("hasRole('PARTS_SPECIALIST')")
    @Operation(summary = "Link a SparePart to a compatible VehicleModel (Parts Specialist; HTTP 409 on duplicate pair)")
    public ResponseEntity<VehicleModelResponse> linkCompatibleVehicle(
            @PathVariable Long id,
            @PathVariable Long vehicleId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vehicleModelService.linkSparePartToVehicle(id, vehicleId));
    }

    @DeleteMapping("/{id}/compatible-vehicles/{vehicleId}")
    @PreAuthorize("hasRole('PARTS_SPECIALIST')")
    @Operation(summary = "Unlink a compatible VehicleModel from a SparePart (Parts Specialist)")
    public ResponseEntity<Void> unlinkCompatibleVehicle(
            @PathVariable Long id,
            @PathVariable Long vehicleId) {
        vehicleModelService.unlinkSparePartFromVehicle(id, vehicleId);
        return ResponseEntity.noContent().build();
    }

    // ==================== US-11: SparePart <-> Supplier Sourcing Matrix ====================
    @GetMapping("/{id}/suppliers")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "List approved Suppliers linked to a SparePart (US-11)")
    public ResponseEntity<List<SupplierResponse>> listLinkedSuppliers(@PathVariable Long id) {
        return ResponseEntity.ok(supplierService.listSuppliersForSparePart(id));
    }

    @PostMapping("/{id}/suppliers/{supplierId}")
    @PreAuthorize("hasRole('PROCUREMENT_OFFICER')")
    @Operation(summary = "Associate a Supplier with a SparePart (Procurement Officer; HTTP 409 on duplicate pair)")
    public ResponseEntity<SupplierResponse> linkSupplier(
            @PathVariable Long id,
            @PathVariable Long supplierId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supplierService.linkSupplierToSparePart(id, supplierId));
    }

    @DeleteMapping("/{id}/suppliers/{supplierId}")
    @PreAuthorize("hasRole('PROCUREMENT_OFFICER')")
    @Operation(summary = "Unlink a Supplier from a SparePart (Procurement Officer)")
    public ResponseEntity<Void> unlinkSupplier(
            @PathVariable Long id,
            @PathVariable Long supplierId) {
        supplierService.unlinkSupplierFromSparePart(id, supplierId);
        return ResponseEntity.noContent().build();
    }
}
