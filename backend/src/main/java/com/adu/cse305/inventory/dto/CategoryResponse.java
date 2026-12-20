/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: CategoryResponse.java - Response DTO representing a persisted Category (US-02 / TSK-103)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Category;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Read-only representation of Category preserving categoryName and description.
 */
@Schema(description = "Persisted Category representation")
public record CategoryResponse(
        Long id,
        String categoryName,
        String description
) {
    public static CategoryResponse fromEntity(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getCategoryName(),
                category.getDescription()
        );
    }
}
