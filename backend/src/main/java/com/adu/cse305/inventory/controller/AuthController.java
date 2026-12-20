/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: AuthController.java - Authentication endpoint issuing role-scoped JWT tokens (US-01 / TSK-101)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.AuthResponse;
import com.adu.cse305.inventory.dto.LoginRequest;
import com.adu.cse305.inventory.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes POST /api/auth/login for WarehouseStaff credential verification.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "US-01 WarehouseStaff login and JWT session issuance")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate WarehouseStaff and issue role-scoped Bearer JWT")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.authenticate(request));
    }
}
