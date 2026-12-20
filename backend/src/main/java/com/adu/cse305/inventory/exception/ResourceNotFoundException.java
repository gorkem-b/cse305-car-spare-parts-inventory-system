/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ResourceNotFoundException.java - Domain exception mapped to HTTP 404 Not Found
 */
package com.adu.cse305.inventory.exception;

/**
 * Thrown when a requested entity (WarehouseStaff, Category, Shelf, or SparePart) cannot be found by ID.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
