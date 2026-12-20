/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: LoginRequest.java - Request DTO for staff credential authentication (US-01)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Carries employeeNumber and plaintext password to POST /api/auth/login.
 */
@Schema(description = "Credentials payload for WarehouseStaff authentication")
public record LoginRequest(
        @Schema(description = "Unique employee identifier", example = "EMP-001")
        @NotBlank(message = "employeeNumber is required")
        String employeeNumber,

        @Schema(description = "Account password", example = "Manager@123")
        @NotBlank(message = "password is required")
        String password
) {
}
