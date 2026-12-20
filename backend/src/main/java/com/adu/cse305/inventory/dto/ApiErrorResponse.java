/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ApiErrorResponse.java - Standardized JSON error envelope returned by GlobalExceptionHandler and security filters
 */
package com.adu.cse305.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

/**
 * Uniform error response payload for HTTP 400, 401, 403, 404, 409, and 422 responses.
 */
@Schema(description = "Standardized REST API error payload")
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
