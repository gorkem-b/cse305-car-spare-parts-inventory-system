/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransactionResponse.java - Response DTO exposing StockTransaction audit details (US-05, US-07)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Role;
import com.adu.cse305.inventory.entity.StockTransaction;
import com.adu.cse305.inventory.entity.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Immutable representation of a recorded StockTransaction including linked SparePart and WarehouseStaff info.
 */
@Schema(description = "Recorded StockTransaction audit entry with linked SparePart and WarehouseStaff attribution")
public record StockTransactionResponse(
        Long id,
        String transactionNumber,
        LocalDateTime date,
        TransactionType transactionType,
        Integer quantity,
        Integer currentPartStockQuantity,
        Long sparePartId,
        String partNumber,
        String partName,
        Long warehouseStaffId,
        String employeeNumber,
        String employeeFullName,
        Role employeeRole
) {
    public static StockTransactionResponse fromEntity(StockTransaction tx) {
        return new StockTransactionResponse(
                tx.getId(),
                tx.getTransactionNumber(),
                tx.getDate(),
                tx.getTransactionType(),
                tx.getQuantity(),
                tx.getSparePart().getStockQuantity(),
                tx.getSparePart().getId(),
                tx.getSparePart().getPartNumber(),
                tx.getSparePart().getName(),
                tx.getWarehouseStaff().getId(),
                tx.getWarehouseStaff().getEmployeeNumber(),
                tx.getWarehouseStaff().getFullName(),
                tx.getWarehouseStaff().getRole()
        );
    }
}
