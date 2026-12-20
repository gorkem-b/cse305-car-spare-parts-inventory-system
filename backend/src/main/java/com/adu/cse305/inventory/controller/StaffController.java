/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: StaffController.java - RBAC-guarded WarehouseStaff endpoints (US-01 / TSK-101)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.StaffCreateRequest;
import com.adu.cse305.inventory.dto.StaffResponse;
import com.adu.cse305.inventory.dto.StaffUpdateRequest;
import com.adu.cse305.inventory.security.StaffPrincipal;
import com.adu.cse305.inventory.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Enforces Assignment #2 WarehouseStaff RBAC rules:
 * - All 4 authenticated roles: GET /api/staff/me (Read Self)
 * - WAREHOUSE_MANAGER only: GET / POST / PUT / DELETE /api/staff (Full CRUD)
 */
@RestController
@RequestMapping("/api/staff")
@Tag(name = "WarehouseStaff", description = "US-01 WarehouseStaff self-profile and manager CRUD endpoints")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Retrieve authenticated employee profile (R Self)")
    public ResponseEntity<StaffResponse> currentProfile(@AuthenticationPrincipal StaffPrincipal principal) {
        return ResponseEntity.ok(staffService.getStaffProfileByEmployeeNumber(principal.getEmployeeNumber()));
    }

    @GetMapping
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @Operation(summary = "List all WarehouseStaff accounts (Warehouse Manager only)")
    public ResponseEntity<List<StaffResponse>> listStaff() {
        return ResponseEntity.ok(staffService.listAllStaff());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER') or #id == authentication.principal.id")
    @Operation(summary = "Retrieve WarehouseStaff by ID (Warehouse Manager or own profile)")
    public ResponseEntity<StaffResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(staffService.getStaffById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @Operation(summary = "Register a new WarehouseStaff employee (Warehouse Manager only)")
    public ResponseEntity<StaffResponse> registerStaff(@Valid @RequestBody StaffCreateRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(staffService.registerStaff(payload));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @Operation(summary = "Update WarehouseStaff details and role (Warehouse Manager only)")
    public ResponseEntity<StaffResponse> modifyStaff(
            @PathVariable Long id,
            @Valid @RequestBody StaffUpdateRequest payload) {
        return ResponseEntity.ok(staffService.updateStaff(id, payload));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @Operation(summary = "Delete a WarehouseStaff account (Warehouse Manager only)")
    public ResponseEntity<Void> removeStaff(
            @PathVariable Long id,
            @AuthenticationPrincipal StaffPrincipal principal) {
        staffService.deleteStaff(id, principal.getEmployeeNumber());
        return ResponseEntity.noContent().build();
    }
}
