/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfResponse.java - Response DTO representing a physical Shelf with live occupancy metrics (US-03, US-12)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Shelf;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Read-only representation of a physical Shelf exposing shelfCode, aisleNumber, capacity,
 * occupiedUnits, remainingCapacity, and occupancyPercentage (SUM(stockQuantity) / capacity * 100).
 */
@Schema(description = "Persisted physical Shelf representation with occupancy metrics")
public record ShelfResponse(
        Long id,
        String shelfCode,
        String aisleNumber,
        Integer capacity,
        Long occupiedUnits,
        Long remainingCapacity,
        Double occupancyPercentage,
        Long storedPartCount
) {
    public static ShelfResponse fromEntity(Shelf shelf) {
        return fromEntity(shelf, 0L, 0L);
    }

    public static ShelfResponse fromEntity(Shelf shelf, long occupiedUnits, long storedPartCount) {
        int cap = shelf.getCapacity() == null ? 0 : shelf.getCapacity();
        long remaining = Math.max(0L, cap - occupiedUnits);
        double pct = cap > 0
                ? Math.round((occupiedUnits * 10000.0) / cap) / 100.0
                : 0.0;
        return new ShelfResponse(
                shelf.getId(),
                shelf.getShelfCode(),
                shelf.getAisleNumber(),
                shelf.getCapacity(),
                occupiedUnits,
                remaining,
                pct,
                storedPartCount
        );
    }
}
