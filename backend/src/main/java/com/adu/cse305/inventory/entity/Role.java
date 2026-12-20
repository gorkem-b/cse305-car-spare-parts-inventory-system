/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: Role.java - Operational RBAC roles defined in Assignment #2 for WarehouseStaff
 */
package com.adu.cse305.inventory.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Locale;

/**
 * Enumerates the four operational warehouse roles governing Sprint #1 RBAC permissions:
 * - WAREHOUSE_MANAGER: Full CRUD across WarehouseStaff, Category, Shelf, and SparePart
 * - WAREHOUSE_CLERK: R (Self) on Staff; CRUD on Category & Shelf; C, R, U (no Delete) on SparePart
 * - PARTS_SPECIALIST: R (Self) on Staff; Read-only on Category, Shelf, and SparePart
 * - PROCUREMENT_OFFICER: R (Self) on Staff; Read-only on Category, Shelf, and SparePart
 */
public enum Role {
    WAREHOUSE_MANAGER("Warehouse Manager"),
    WAREHOUSE_CLERK("Warehouse Clerk"),
    PARTS_SPECIALIST("Parts Specialist"),
    PROCUREMENT_OFFICER("Procurement Officer");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parses a role from either enum constant name (e.g. WAREHOUSE_MANAGER)
     * or human-readable display label (e.g. Warehouse Manager).
     */
    @JsonCreator
    public static Role fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role must not be blank.");
        }
        String normalized = value.trim();
        for (Role role : values()) {
            if (role.name().equalsIgnoreCase(normalized)
                    || role.displayName.equalsIgnoreCase(normalized)
                    || role.name().equalsIgnoreCase(normalized.replace(' ', '_').toUpperCase(Locale.ROOT))) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unsupported role: " + value);
    }
}
