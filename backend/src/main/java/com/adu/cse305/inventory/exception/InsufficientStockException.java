/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: InsufficientStockException.java - Domain exception mapped to HTTP 422 on negative stock prevention (US-05)
 */
package com.adu.cse305.inventory.exception;

/**
 * Thrown when an OUTBOUND StockTransaction requests more units than the current SparePart.stockQuantity
 * (US-05 BDD Criterion #2: negative-stock prevention returns HTTP 422 Unprocessable Entity).
 */
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String message) {
        super(message);
    }
}
