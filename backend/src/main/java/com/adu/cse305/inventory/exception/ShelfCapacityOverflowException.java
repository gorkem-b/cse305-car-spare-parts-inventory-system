/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfCapacityOverflowException.java - Domain exception mapped to HTTP 422 Unprocessable Entity (US-04)
 */
package com.adu.cse305.inventory.exception;

/**
 * Thrown when a target Shelf's remaining capacity is less than the requested SparePart stockQuantity
 * (US-04 BDD Criterion #2: shelf.capacity - SUM(existing stockQuantity) < new stockQuantity -> HTTP 422).
 */
public class ShelfCapacityOverflowException extends RuntimeException {

    public ShelfCapacityOverflowException(String message) {
        super(message);
    }
}
