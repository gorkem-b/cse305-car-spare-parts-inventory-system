/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: PartRelocationResponse.java - Outcome DTO for capacity-guarded SparePart shelf relocation (US-12 / TSK-305)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Confirms source/destination shelf codes, moved stockQuantity, and updated destination occupancy percentage.
 */
@Schema(description = "Result of a capacity-guarded SparePart relocation between shelves")
public record PartRelocationResponse(
        Long sparePartId,
        String partNumber,
        String partName,
        Integer movedStockQuantity,
        Long sourceShelfId,
        String sourceShelfCode,
        Long targetShelfId,
        String targetShelfCode,
        Double targetShelfOccupancyPercentage
) {
}
