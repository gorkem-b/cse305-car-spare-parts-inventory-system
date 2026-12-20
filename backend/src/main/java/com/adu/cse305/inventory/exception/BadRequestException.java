/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: BadRequestException.java - Domain exception mapped to HTTP 400 Bad Request (US-03 validation & shelfCode duplicates)
 */
package com.adu.cse305.inventory.exception;

/**
 * Thrown when request parameters violate domain validation rules requiring HTTP 400 Bad Request
 * (e.g., Shelf capacity <= 0 or duplicate shelfCode per US-03 BDD Criterion #2).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
