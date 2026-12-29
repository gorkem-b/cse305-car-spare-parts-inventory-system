/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SupplierContactSummary.java - Compact vendor contact summary embedded in Low-Stock Alerts (US-11 / TSK-304b)
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Supplier;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Compact supplier contact details displayed directly beside low-stock alert rows for rapid reordering (US-11).
 */
@Schema(description = "Linked supplier contact summary for low-stock reordering")
public record SupplierContactSummary(
        Long id,
        String companyName,
        String phoneNumber,
        String email
) {
    public static SupplierContactSummary fromEntity(Supplier supplier) {
        return new SupplierContactSummary(
                supplier.getId(),
                supplier.getCompanyName(),
                supplier.getPhoneNumber(),
                supplier.getEmail()
        );
    }
}
