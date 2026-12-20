/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: AuthService.java - Credential verification and role-scoped JWT issuance for WarehouseStaff (US-01)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.AuthResponse;
import com.adu.cse305.inventory.dto.LoginRequest;
import com.adu.cse305.inventory.entity.WarehouseStaff;
import com.adu.cse305.inventory.repository.WarehouseStaffRepository;
import com.adu.cse305.inventory.security.JwtTokenProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifies WarehouseStaff employeeNumber and BCrypt passwordHash before issuing a role-scoped JWT token.
 */
@Service
public class AuthService {

    private final WarehouseStaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
            WarehouseStaffRepository staffRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider) {
        this.staffRepository = staffRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * Authenticates a warehouse employee and returns a signed Bearer JWT session token (US-01 BDD #1).
     */
    @Transactional(readOnly = true)
    public AuthResponse authenticate(LoginRequest request) {
        String normalizedEmpNo = request.employeeNumber().trim();
        WarehouseStaff staff = staffRepository.findByEmployeeNumberIgnoreCase(normalizedEmpNo)
                .orElseThrow(() -> new BadCredentialsException("Invalid employeeNumber or password."));

        if (!passwordEncoder.matches(request.password(), staff.getPasswordHash())) {
            throw new BadCredentialsException("Invalid employeeNumber or password.");
        }

        String token = jwtTokenProvider.generateToken(staff);
        return new AuthResponse(
                token,
                "Bearer",
                staff.getId(),
                staff.getEmployeeNumber(),
                staff.getFullName(),
                staff.getRole()
        );
    }
}
