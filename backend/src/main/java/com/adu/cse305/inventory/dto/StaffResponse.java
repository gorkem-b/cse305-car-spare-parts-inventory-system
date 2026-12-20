/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: StaffResponse.java - Response DTO exposing safe WarehouseStaff attributes without passwordHash
 */
package com.adu.cse305.inventory.dto;

import com.adu.cse305.inventory.entity.Role;
import com.adu.cse305.inventory.entity.WarehouseStaff;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Read-only representation of WarehouseStaff matching Assignment #1 attributes.
 */
@Schema(description = "WarehouseStaff profile response")
public record StaffResponse(
        Long id,
        String employeeNumber,
        String fullName,
        Role role
) {
    /** Maps a WarehouseStaff entity to a safe response DTO omitting passwordHash. */
    public static StaffResponse fromEntity(WarehouseStaff staff) {
        return new StaffResponse(
                staff.getId(),
                staff.getEmployeeNumber(),
                staff.getFullName(),
                staff.getRole()
        );
    }
}
