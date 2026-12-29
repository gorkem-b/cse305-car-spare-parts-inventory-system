/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: VehicleModelResponse.java - Response DTO representing a persisted VehicleModel (US-08, US-09)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.VehicleModel;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Read-only representation of a VehicleModel including count of linked compatible SpareParts.
 */
@Schema(description = "Persisted VehicleModel catalog entry")
public record VehicleModelResponse(
        Long id,
        String make,
        String modelName,
        Integer productionYear,
        Long compatiblePartCount
) {
    public static VehicleModelResponse fromEntity(VehicleModel entity, long compatiblePartCount) {
        return new VehicleModelResponse(
                entity.getId(),
                entity.getMake(),
                entity.getModelName(),
                entity.getProductionYear(),
                compatiblePartCount
        );
    }
}
