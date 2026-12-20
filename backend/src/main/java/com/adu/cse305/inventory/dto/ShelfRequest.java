/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfRequest.java - Request DTO for configuring physical Shelf storage units (US-03 / TSK-105)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Validated payload carrying shelfCode, aisleNumber, and positive integer capacity (> 0).
 */
@Schema(description = "Payload for creating or updating a physical warehouse Shelf")
public record ShelfRequest(
        @Schema(description = "Unique physical shelf code", example = "A1-S01")
        @NotBlank(message = "shelfCode is required")
        @Size(max = 50, message = "shelfCode must not exceed 50 characters")
        String shelfCode,

        @Schema(description = "Designated warehouse aisle identifier", example = "Aisle-01")
        @NotBlank(message = "aisleNumber is required")
        @Size(max = 50, message = "aisleNumber must not exceed 50 characters")
        String aisleNumber,

        @Schema(description = "Maximum unit storage capacity (must be strictly > 0)", example = "100")
        @NotNull(message = "capacity is required")
        @Positive(message = "capacity must be greater than 0")
        Integer capacity
) {
}
