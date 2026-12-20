/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: DuplicateResourceException.java - Domain exception mapped to HTTP 409 Conflict (US-01, US-02, US-04)
 */
package com.adu.cse305.inventory.exception;

/**
 * Thrown when a unique resource constraint or referential integrity rule is violated requiring HTTP 409 Conflict
 * (e.g., duplicate employeeNumber, case-insensitive duplicate categoryName, or duplicate partNumber).
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
