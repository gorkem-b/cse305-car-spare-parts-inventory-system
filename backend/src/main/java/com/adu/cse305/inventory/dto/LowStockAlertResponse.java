/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: LowStockAlertResponse.java - Response DTO for real-time Low-Stock Watchlist entries (US-06 / TSK-203)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.SparePart;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Represents a SparePart currently at or below minimumStockLevel along with shortage severity.
 */
@Schema(description = "Low-stock alert item sorted by shortage severity")
public record LowStockAlertResponse(
        Long sparePartId,
        String partNumber,
        String name,
        String brand,
        String categoryName,
        String shelfCode,
        String aisleNumber,
        BigDecimal unitPrice,
        Integer stockQuantity,
        Integer minimumStockLevel,
        Integer shortageAmount,
        String severity
) {
    public static LowStockAlertResponse fromEntity(SparePart part) {
        int shortage = Math.max(0, part.getMinimumStockLevel() - part.getStockQuantity());
        String severity;
        if (part.getStockQuantity() <= 0) {
            severity = "OUT_OF_STOCK";
        } else if (part.getMinimumStockLevel() > 0 && part.getStockQuantity() * 2 <= part.getMinimumStockLevel()) {
            severity = "CRITICAL";
        } else {
            severity = "LOW_STOCK";
        }
        return new LowStockAlertResponse(
                part.getId(),
                part.getPartNumber(),
                part.getName(),
                part.getBrand(),
                part.getCategory().getCategoryName(),
                part.getShelf().getShelfCode(),
                part.getShelf().getAisleNumber(),
                part.getUnitPrice(),
                part.getStockQuantity(),
                part.getMinimumStockLevel(),
                shortage,
                severity
        );
    }
}
