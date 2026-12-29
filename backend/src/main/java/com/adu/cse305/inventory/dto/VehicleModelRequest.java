/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: VehicleModelRequest.java - Request payload for VehicleModel registration & updates (US-08 / TSK-301a)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Validated input DTO for registering or updating a VehicleModel record.
 */
@Schema(description = "Payload for VehicleModel creation and update (US-08)")
public record VehicleModelRequest(
        @NotBlank(message = "Vehicle make is required.")
        @Size(max = 100, message = "Vehicle make must not exceed 100 characters.")
        String make,

        @NotBlank(message = "Vehicle modelName is required.")
        @Size(max = 120, message = "Vehicle modelName must not exceed 120 characters.")
        String modelName,

        @NotNull(message = "Vehicle productionYear is required.")
        @Min(value = 1950, message = "Vehicle productionYear must be between 1950 and 2100.")
        @Max(value = 2100, message = "Vehicle productionYear must be between 1950 and 2100.")
        Integer productionYear
) {
}
