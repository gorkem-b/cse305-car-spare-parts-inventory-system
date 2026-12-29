/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SupplierController.java - RBAC-guarded Supplier vendor directory & supplied parts endpoints (US-10, US-11)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.dto.SupplierRequest;
import com.adu.cse305.inventory.dto.SupplierResponse;
import com.adu.cse305.inventory.service.SupplierService;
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
 * Exposes /api/suppliers enforcing Assignment #2 RBAC permissions (Page 6):
 * - Read & Sourcing Lookup: all 4 roles
 * - Create, Update, Delete: PROCUREMENT_OFFICER only
 */
@RestController
@RequestMapping("/api/suppliers")
@Tag(name = "Suppliers", description = "US-10 & US-11 Supplier vendor directory and M:N part sourcing")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "List or search Supplier vendor directory records")
    public ResponseEntity<List<SupplierResponse>> listSuppliers(
            @RequestParam(name = "q", required = false) String query) {
        return ResponseEntity.ok(supplierService.listSuppliers(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Retrieve a Supplier by ID")
    public ResponseEntity<SupplierResponse> getSupplier(@PathVariable Long id) {
        return ResponseEntity.ok(supplierService.getSupplierById(id));
    }

    @GetMapping("/{id}/spare-parts")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "List SpareParts supplied by the specified Supplier (US-11)")
    public ResponseEntity<List<SparePartResponse>> listSuppliedParts(@PathVariable Long id) {
        return ResponseEntity.ok(supplierService.listSparePartsForSupplier(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('PROCUREMENT_OFFICER')")
    @Operation(summary = "Create a Supplier vendor record (Procurement Officer only)")
    public ResponseEntity<SupplierResponse> createSupplier(@Valid @RequestBody SupplierRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supplierService.createSupplier(payload));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PROCUREMENT_OFFICER')")
    @Operation(summary = "Update a Supplier vendor record (Procurement Officer only)")
    public ResponseEntity<SupplierResponse> updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody SupplierRequest payload) {
        return ResponseEntity.ok(supplierService.updateSupplier(id, payload));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('PROCUREMENT_OFFICER')")
    @Operation(summary = "Delete a Supplier vendor record (Procurement Officer only)")
    public ResponseEntity<Void> deleteSupplier(@PathVariable Long id) {
        supplierService.deleteSupplier(id);
        return ResponseEntity.noContent().build();
    }
}
