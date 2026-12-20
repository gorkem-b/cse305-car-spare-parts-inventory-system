/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfController.java - RBAC-guarded Shelf configuration and aisleNumber filter endpoints (US-03 / TSK-105)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.ShelfRequest;
import com.adu.cse305.inventory.dto.ShelfResponse;
import com.adu.cse305.inventory.service.ShelfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Exposes /api/shelves enforcing Assignment #2 RBAC permissions:
 * - Read & aisleNumber filter: all 4 roles
 * - Create, Update, Delete: WAREHOUSE_MANAGER and WAREHOUSE_CLERK
 * - HTTP 400 on capacity <= 0 or duplicate shelfCode (US-03 BDD #2)
 */
@RestController
@RequestMapping("/api/shelves")
@Tag(name = "Shelves", description = "US-03 Physical Shelf storage setup and aisleNumber filtering")
public class ShelfController {

    private final ShelfService shelfService;

    public ShelfController(ShelfService shelfService) {
        this.shelfService = shelfService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "List warehouse shelves with optional aisleNumber filter")
    public ResponseEntity<List<ShelfResponse>> listShelves(
            @RequestParam(name = "aisleNumber", required = false) String aisleNumber) {
        return ResponseEntity.ok(shelfService.listShelves(aisleNumber));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Retrieve a physical Shelf by ID")
    public ResponseEntity<ShelfResponse> findShelf(@PathVariable Long id) {
        return ResponseEntity.ok(shelfService.getShelfById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Configure a new physical Shelf (HTTP 400 if capacity <= 0 or duplicate shelfCode)")
    public ResponseEntity<ShelfResponse> createShelf(@Valid @RequestBody ShelfRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shelfService.createShelf(payload));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Update a physical Shelf (HTTP 400 if capacity <= 0 or duplicate shelfCode)")
    public ResponseEntity<ShelfResponse> updateShelf(
            @PathVariable Long id,
            @Valid @RequestBody ShelfRequest payload) {
        return ResponseEntity.ok(shelfService.updateShelf(id, payload));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Delete an empty Shelf unit")
    public ResponseEntity<Void> removeShelf(@PathVariable Long id) {
        shelfService.deleteShelf(id);
        return ResponseEntity.noContent().build();
    }
}
