/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: PartRelocationRequest.java - Payload requesting SparePart relocation to a target Shelf (US-12 / TSK-305)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO specifying the destination Shelf ID when relocating a SparePart.
 */
@Schema(description = "Payload for relocating a SparePart to another physical Shelf (US-12)")
public record PartRelocationRequest(
        @NotNull(message = "targetShelfId is required for part relocation.")
        Long targetShelfId
) {
}
