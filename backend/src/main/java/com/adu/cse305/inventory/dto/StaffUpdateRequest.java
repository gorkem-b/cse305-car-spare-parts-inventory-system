/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: StaffUpdateRequest.java - Request DTO for updating an existing WarehouseStaff account (US-01)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Validated payload for updating WarehouseStaff attributes; password is optional when unchanged.
 */
@Schema(description = "Payload to update an existing WarehouseStaff employee")
public record StaffUpdateRequest(
        @Schema(description = "Unique employee number", example = "EMP-102")
        @NotBlank(message = "employeeNumber is required")
        @Size(max = 50, message = "employeeNumber must not exceed 50 characters")
        String employeeNumber,

        @Schema(description = "Employee full name", example = "Ahmet Demir")
        @NotBlank(message = "fullName is required")
        @Size(max = 150, message = "fullName must not exceed 150 characters")
        String fullName,

        @Schema(description = "Operational RBAC role", example = "WAREHOUSE_CLERK")
        @NotNull(message = "role is required")
        Role role,

        @Schema(description = "Optional replacement password (leave null/blank to retain existing password)")
        @Size(min = 6, max = 100, message = "password must be between 6 and 100 characters when provided")
        String password
) {
}
