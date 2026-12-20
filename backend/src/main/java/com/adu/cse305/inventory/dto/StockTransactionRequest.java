/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransactionRequest.java - Request DTO for recording INBOUND/OUTBOUND stock movements (US-05)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Carries inputs to POST /api/stock-transactions; transactionNumber and date default automatically if omitted.
 */
@Schema(description = "Payload for recording an append-only INBOUND or OUTBOUND StockTransaction")
public record StockTransactionRequest(
        @Schema(description = "Optional unique transaction number (auto-generated if omitted)", example = "TX-2026-0001")
        @Size(max = 60, message = "transactionNumber must not exceed 60 characters")
        String transactionNumber,

        @Schema(description = "Optional transaction timestamp (defaults to current server time)")
        LocalDateTime date,

        @Schema(description = "Stock movement type: INBOUND or OUTBOUND", example = "INBOUND")
        @NotNull(message = "transactionType is required")
        TransactionType transactionType,

        @Schema(description = "Strictly positive quantity to add or deduct", example = "15")
        @NotNull(message = "quantity is required")
        @Positive(message = "quantity must be a positive integer greater than 0")
        Integer quantity,

        @Schema(description = "Target SparePart primary key ID", example = "1")
        @NotNull(message = "sparePartId is required")
        Long sparePartId
) {
}
