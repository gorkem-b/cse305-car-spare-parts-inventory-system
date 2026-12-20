/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: TransactionType.java - Enum representing INBOUND and OUTBOUND stock movements (US-05)
 */
package com.adu.cse305.inventory.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Locale;

/**
 * Classifies physical inventory movement direction for append-only StockTransaction records.
 */
public enum TransactionType {
    INBOUND,
    OUTBOUND;

    /**
     * Parses a TransactionType case-insensitively and rejects invalid movement types (HTTP 400).
     */
    @JsonCreator
    public static TransactionType fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("transactionType must not be blank.");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (TransactionType type : values()) {
            if (type.name().equals(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unsupported transactionType: " + value + ". Allowed: INBOUND, OUTBOUND.");
    }
}
