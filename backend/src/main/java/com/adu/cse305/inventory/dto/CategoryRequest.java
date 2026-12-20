/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: CategoryRequest.java - Request DTO for creating and updating Category records (US-02 / TSK-103)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Validated payload carrying categoryName and description from Assignment #1.
 */
@Schema(description = "Payload for creating or updating a spare part Category")
public record CategoryRequest(
        @Schema(description = "Unique functional category name (case-insensitive)", example = "Braking System")
        @NotBlank(message = "categoryName is required")
        @Size(max = 100, message = "categoryName must not exceed 100 characters")
        String categoryName,

        @Schema(description = "Functional group description", example = "Brake pads, rotors, calipers, and hydraulic lines")
        @Size(max = 2000, message = "description must not exceed 2000 characters")
        String description
) {
}
