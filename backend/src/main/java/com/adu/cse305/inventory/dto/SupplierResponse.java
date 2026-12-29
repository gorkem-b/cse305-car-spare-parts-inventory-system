/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SupplierResponse.java - Response DTO representing a Supplier vendor record (US-10, US-11)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Supplier;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Read-only representation of a Supplier including linked SparePart sourcing count.
 */
@Schema(description = "Persisted Supplier vendor directory entry")
public record SupplierResponse(
        Long id,
        String companyName,
        String phoneNumber,
        String email,
        String address,
        Long suppliedPartCount
) {
    public static SupplierResponse fromEntity(Supplier entity, long suppliedPartCount) {
        return new SupplierResponse(
                entity.getId(),
                entity.getCompanyName(),
                entity.getPhoneNumber(),
                entity.getEmail(),
                entity.getAddress(),
                suppliedPartCount
        );
    }
}
