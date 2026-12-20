/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartRequest.java - Request DTO for registering and updating SparePart items (US-04 / TSK-107b)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Validated payload carrying exact SparePart conceptual attributes plus Category and Shelf foreign keys.
 */
@Schema(description = "Payload for registering or updating a master SparePart item")
public record SparePartRequest(
        @Schema(description = "Unique OEM or catalog part number", example = "BRK-PAD-001")
        @NotBlank(message = "partNumber is required")
        @Size(max = 80, message = "partNumber must not exceed 80 characters")
        String partNumber,

        @Schema(description = "Descriptive spare part name", example = "Ceramic Front Brake Pad Set")
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must not exceed 150 characters")
        String name,

        @Schema(description = "Manufacturer brand", example = "Bosch")
        @NotBlank(message = "brand is required")
        @Size(max = 100, message = "brand must not exceed 100 characters")
        String brand,

        @Schema(description = "Unit selling/valuation price", example = "49.95")
        @NotNull(message = "unitPrice is required")
        @DecimalMin(value = "0.00", inclusive = true, message = "unitPrice must be zero or positive")
        @Digits(integer = 10, fraction = 2, message = "unitPrice must fit NUMERIC(12,2)")
        BigDecimal unitPrice,

        @Schema(description = "Initial or current stock quantity stored on the assigned Shelf", example = "25")
        @NotNull(message = "stockQuantity is required")
        @Min(value = 0, message = "stockQuantity must be zero or positive")
        Integer stockQuantity,

        @Schema(description = "Minimum stock threshold attribute", example = "10")
        @NotNull(message = "minimumStockLevel is required")
        @Min(value = 0, message = "minimumStockLevel must be zero or positive")
        Integer minimumStockLevel,

        @Schema(description = "Mandatory foreign key ID of assigned Category", example = "1")
        @NotNull(message = "categoryId is required")
        Long categoryId,

        @Schema(description = "Mandatory foreign key ID of assigned physical Shelf", example = "1")
        @NotNull(message = "shelfId is required")
        Long shelfId
) {
}
