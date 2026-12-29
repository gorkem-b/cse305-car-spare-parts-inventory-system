/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: LowStockAlertResponse.java - Low-Stock Watchlist DTO enriched with linked Supplier contacts (US-06, US-11)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.entity.Supplier;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Represents a SparePart at or below minimumStockLevel with shortage severity and linked vendor contacts.
 */
@Schema(description = "Low-stock alert item sorted by shortage severity with linked Supplier contacts")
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
        String severity,
        List<SupplierContactSummary> linkedSuppliers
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
        List<SupplierContactSummary> suppliers = part.getSuppliers() == null
                ? List.of()
                : part.getSuppliers().stream()
                .sorted(Comparator.comparing(
                        s -> s.getCompanyName() == null ? "" : s.getCompanyName(),
                        String.CASE_INSENSITIVE_ORDER))
                .map(SupplierContactSummary::fromEntity)
                .toList();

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
                severity,
                suppliers
        );
    }
}
