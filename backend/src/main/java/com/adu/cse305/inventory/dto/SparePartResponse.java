/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartResponse.java - Response DTO representing a cataloged SparePart with Category & Shelf links (US-04)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.SparePart;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Read-only representation of SparePart including its mandatory 1:1..* Category and Shelf associations.
 */
@Schema(description = "Persisted SparePart master catalog item with Category and Shelf details")
public record SparePartResponse(
        Long id,
        String partNumber,
        String name,
        String brand,
        BigDecimal unitPrice,
        Integer stockQuantity,
        Integer minimumStockLevel,
        Long categoryId,
        String categoryName,
        Long shelfId,
        String shelfCode,
        String aisleNumber
) {
    public static SparePartResponse fromEntity(SparePart part) {
        return new SparePartResponse(
                part.getId(),
                part.getPartNumber(),
                part.getName(),
                part.getBrand(),
                part.getUnitPrice(),
                part.getStockQuantity(),
                part.getMinimumStockLevel(),
                part.getCategory().getId(),
                part.getCategory().getCategoryName(),
                part.getShelf().getId(),
                part.getShelf().getShelfCode(),
                part.getShelf().getAisleNumber()
        );
    }
}
