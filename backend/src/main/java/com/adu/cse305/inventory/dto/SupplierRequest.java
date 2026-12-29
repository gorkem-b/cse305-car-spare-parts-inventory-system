/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SupplierRequest.java - Request payload for Supplier vendor directory CRUD (US-10 / TSK-303a)
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated input DTO enforcing RFC-compliant email and normalized phoneNumber format (US-10 BDD #1 & #2).
 */
@Schema(description = "Payload for Supplier creation and update (US-10)")
public record SupplierRequest(
        @NotBlank(message = "Supplier companyName is required.")
        @Size(max = 150, message = "Supplier companyName must not exceed 150 characters.")
        String companyName,

        @NotBlank(message = "Supplier phoneNumber is required.")
        @Pattern(
                regexp = "^\\+?[0-9][0-9\\s()\\-]{6,24}$",
                message = "Supplier phoneNumber must contain 7 to 20 digits and valid phone characters."
        )
        String phoneNumber,

        @NotBlank(message = "Supplier email is required.")
        @Email(
                regexp = "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$",
                message = "Supplier email must be a valid RFC-formatted email address."
        )
        @Size(max = 160, message = "Supplier email must not exceed 160 characters.")
        String email,

        @NotBlank(message = "Supplier address is required.")
        @Size(max = 300, message = "Supplier address must not exceed 300 characters.")
        String address
) {
}
