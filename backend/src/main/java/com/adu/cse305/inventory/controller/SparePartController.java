/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartController.java - RBAC-guarded SparePart catalog, search, and capacity-checked CRUD (US-04)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.SparePartRequest;
import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.service.SparePartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Exposes /api/spare-parts enforcing Assignment #2 RBAC permissions:
 * - Read & Search (q, categoryId): all 4 roles
 * - Create & Update: WAREHOUSE_MANAGER and WAREHOUSE_CLERK
 * - Delete: WAREHOUSE_MANAGER only (Warehouse Clerk is prohibited from deleting SparePart records)
 */
@RestController
@RequestMapping("/api/spare-parts")
@Tag(name = "SpareParts", description = "US-04 Master SparePart catalog, search, and shelf capacity guards")
public class SparePartController {

    private final SparePartService sparePartService;

    public SparePartController(SparePartService sparePartService) {
        this.sparePartService = sparePartService;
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
}
