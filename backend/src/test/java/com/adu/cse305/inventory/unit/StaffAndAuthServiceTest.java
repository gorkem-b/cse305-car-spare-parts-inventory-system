/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: StaffAndAuthServiceTest.java - Unit tests for Role, JwtTokenProvider, AuthService, and StaffService (TSK-102)
 */
package com.adu.cse305.inventory.unit;

import com.adu.cse305.inventory.dto.*;
import com.adu.cse305.inventory.entity.Role;
import com.adu.cse305.inventory.entity.WarehouseStaff;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.repository.StockTransactionRepository;
import com.adu.cse305.inventory.repository.WarehouseStaffRepository;
import com.adu.cse305.inventory.security.JwtTokenProvider;
import com.adu.cse305.inventory.service.AuthService;
import com.adu.cse305.inventory.service.StaffService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Verifies US-01 unit-level behavior: role parsing, HS256 JWT token lifecycle,
 * credential verification, unique employeeNumber checks, and self-deletion guards.
 */
@ExtendWith(MockitoExtension.class)
class StaffAndAuthServiceTest {

    @Mock
    private WarehouseStaffRepository staffRepository;
    @Mock
    private StockTransactionRepository stockTransactionRepository;

    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider jwtTokenProvider;
    private AuthService authService;
    private StaffService staffService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtTokenProvider = new JwtTokenProvider(
                "unit-test-secret-key-for-cse305-sprint1-251805044",
                3600000L,
                new ObjectMapper());
        authService = new AuthService(staffRepository, passwordEncoder, jwtTokenProvider);
        staffService = new StaffService(staffRepository, stockTransactionRepository, passwordEncoder);
    }

    @Test
    void roleEnumParsesBothConstantNameAndDisplayLabel() {
        assertEquals(Role.WAREHOUSE_MANAGER, Role.fromValue("WAREHOUSE_MANAGER"));
        assertEquals(Role.WAREHOUSE_CLERK, Role.fromValue("Warehouse Clerk"));
        assertEquals(Role.PARTS_SPECIALIST, Role.fromValue("parts specialist"));
        assertEquals(Role.PROCUREMENT_OFFICER, Role.fromValue("Procurement Officer"));
        assertEquals("Warehouse Manager", Role.WAREHOUSE_MANAGER.getDisplayName());
        assertThrows(IllegalArgumentException.class, () -> Role.fromValue(" "));
        assertThrows(IllegalArgumentException.class, () -> Role.fromValue("SYSTEM_ADMIN"));
    }

    @Test
    void jwtTokenProviderValidatesGenuineTokenAndRejectsTamperedOrMalformedTokens() {
        WarehouseStaff manager = new WarehouseStaff("EMP-001", "Görkem Manager", Role.WAREHOUSE_MANAGER, "hash");
        manager.setId(1L);

        String token = jwtTokenProvider.generateToken(manager);
        assertTrue(jwtTokenProvider.validateToken(token));
        assertEquals("EMP-001", jwtTokenProvider.extractEmployeeNumber(token));

        assertFalse(jwtTokenProvider.validateToken(null));
        assertFalse(jwtTokenProvider.validateToken("   "));
        assertFalse(jwtTokenProvider.validateToken("not-a-jwt"));
        assertFalse(jwtTokenProvider.validateToken(token + "tampered"));
        assertThrows(IllegalArgumentException.class, () -> jwtTokenProvider.extractEmployeeNumber("bad"));
    }

    @Test
    void authServiceIssuesTokenOnValidCredentialsAndRejectsInvalidOnes() {
        String encoded = passwordEncoder.encode("Secret@123");
        WarehouseStaff clerk = new WarehouseStaff("EMP-200", "Warehouse Clerk One", Role.WAREHOUSE_CLERK, encoded);
        clerk.setId(5L);

        when(staffRepository.findByEmployeeNumberIgnoreCase("EMP-200")).thenReturn(Optional.of(clerk));

        AuthResponse response = authService.authenticate(new LoginRequest(" EMP-200 ", "Secret@123"));
        assertEquals("Bearer", response.tokenType());
        assertEquals("EMP-200", response.employeeNumber());
        assertEquals(Role.WAREHOUSE_CLERK, response.role());
        assertTrue(jwtTokenProvider.validateToken(response.token()));

        assertThrows(BadCredentialsException.class,
                () -> authService.authenticate(new LoginRequest("EMP-200", "WrongPassword")));

        when(staffRepository.findByEmployeeNumberIgnoreCase("EMP-999")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class,
                () -> authService.authenticate(new LoginRequest("EMP-999", "Secret@123")));
    }

    @Test
    void staffServiceHandlesCrudAndRejectsDuplicateEmployeeNumberOrSelfDelete() {
        when(staffRepository.existsByEmployeeNumberIgnoreCase("EMP-301")).thenReturn(false);
        when(staffRepository.save(any(WarehouseStaff.class))).thenAnswer(inv -> {
            WarehouseStaff saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        StaffResponse created = staffService.registerStaff(
                new StaffCreateRequest(" EMP-301 ", "Ayse Yilmaz", Role.PARTS_SPECIALIST, "Parts@123"));
        assertEquals(10L, created.id());
        assertEquals("EMP-301", created.employeeNumber());
        assertEquals(Role.PARTS_SPECIALIST, created.role());

        when(staffRepository.existsByEmployeeNumberIgnoreCase("EMP-301")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> staffService.registerStaff(
                new StaffCreateRequest("EMP-301", "Duplicate User", Role.WAREHOUSE_CLERK, "Clerk@123")));

        WarehouseStaff existing = new WarehouseStaff("EMP-301", "Ayse Yilmaz", Role.PARTS_SPECIALIST, "oldHash");
        existing.setId(10L);
        when(staffRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(staffRepository.existsByEmployeeNumberIgnoreCaseAndIdNot("EMP-302", 10L)).thenReturn(false);

        StaffResponse updated = staffService.updateStaff(
                10L, new StaffUpdateRequest("EMP-302", "Ayse Kaya", Role.PROCUREMENT_OFFICER, "NewPass@123"));
        assertEquals("EMP-302", updated.employeeNumber());
        assertEquals(Role.PROCUREMENT_OFFICER, updated.role());

        when(staffRepository.findAllByOrderByEmployeeNumberAsc()).thenReturn(List.of(existing));
        assertEquals(1, staffService.listAllStaff().size());
        assertEquals("EMP-302", staffService.getStaffById(10L).employeeNumber());

        assertThrows(BadRequestException.class, () -> staffService.deleteStaff(10L, "EMP-302"));
        staffService.deleteStaff(10L, "EMP-001");
        verify(staffRepository).delete(existing);

        when(staffRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> staffService.getStaffById(999L));
    }
}
