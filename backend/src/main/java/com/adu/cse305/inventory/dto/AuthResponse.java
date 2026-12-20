/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: AuthResponse.java - Response DTO returning signed Bearer JWT and role-scoped staff profile (US-01)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Returned upon successful authentication with signed Bearer token and staff identity attributes.
 */
@Schema(description = "Signed role-scoped JWT token and authenticated WarehouseStaff details")
public record AuthResponse(
        @Schema(description = "Signed HS256 JWT Bearer token")
        String token,

        @Schema(description = "Authorization scheme", example = "Bearer")
        String tokenType,

        @Schema(description = "Database primary key of staff member", example = "1")
        Long id,

        @Schema(description = "Unique employee number", example = "EMP-001")
        String employeeNumber,

        @Schema(description = "Full name of staff member", example = "System Warehouse Manager")
        String fullName,

        @Schema(description = "Assigned RBAC operational role", example = "WAREHOUSE_MANAGER")
        Role role
) {
}
