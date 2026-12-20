/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfResponse.java - Response DTO representing a physical Shelf unit (US-03 / TSK-105)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Shelf;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Read-only representation of a physical Shelf preserving shelfCode, aisleNumber, and capacity.
 */
@Schema(description = "Persisted physical Shelf representation")
public record ShelfResponse(
        Long id,
        String shelfCode,
        String aisleNumber,
        Integer capacity
) {
    public static ShelfResponse fromEntity(Shelf shelf) {
        return new ShelfResponse(
                shelf.getId(),
                shelf.getShelfCode(),
                shelf.getAisleNumber(),
                shelf.getCapacity()
        );
    }
}
