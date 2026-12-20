/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: StaffService.java - Business logic for WarehouseStaff registration and profile management (US-01)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.StaffCreateRequest;
import com.adu.cse305.inventory.dto.StaffResponse;
import com.adu.cse305.inventory.dto.StaffUpdateRequest;
import com.adu.cse305.inventory.entity.WarehouseStaff;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.repository.StockTransactionRepository;
import com.adu.cse305.inventory.repository.WarehouseStaffRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Enforces unique employeeNumber constraints (HTTP 409) and manages WarehouseStaff accounts.
 */
@Service
public class StaffService {

    private final WarehouseStaffRepository staffRepository;
    private final StockTransactionRepository stockTransactionRepository;
    private final PasswordEncoder passwordEncoder;

    public StaffService(
            WarehouseStaffRepository staffRepository,
            StockTransactionRepository stockTransactionRepository,
            PasswordEncoder passwordEncoder) {
        this.staffRepository = staffRepository;
        this.stockTransactionRepository = stockTransactionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public StaffResponse getStaffProfileByEmployeeNumber(String employeeNumber) {
        WarehouseStaff staff = staffRepository.findByEmployeeNumberIgnoreCase(employeeNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "WarehouseStaff profile not found for employeeNumber: " + employeeNumber));
        return StaffResponse.fromEntity(staff);
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> listAllStaff() {
        return staffRepository.findAllByOrderByEmployeeNumberAsc().stream()
                .map(StaffResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public StaffResponse getStaffById(Long id) {
        WarehouseStaff staff = staffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WarehouseStaff not found with id: " + id));
        return StaffResponse.fromEntity(staff);
    }

    @Transactional
    public StaffResponse registerStaff(StaffCreateRequest request) {
        String empNo = request.employeeNumber().trim();
        if (staffRepository.existsByEmployeeNumberIgnoreCase(empNo)) {
            throw new DuplicateResourceException(
                    "WarehouseStaff already exists with employeeNumber: " + empNo);
        }

        WarehouseStaff created = new WarehouseStaff(
                empNo,
                request.fullName().trim(),
                request.role(),
                passwordEncoder.encode(request.password())
        );
        return StaffResponse.fromEntity(staffRepository.save(created));
    }

    @Transactional
    public StaffResponse updateStaff(Long id, StaffUpdateRequest request) {
        WarehouseStaff existing = staffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WarehouseStaff not found with id: " + id));

        String empNo = request.employeeNumber().trim();
        if (staffRepository.existsByEmployeeNumberIgnoreCaseAndIdNot(empNo, id)) {
            throw new DuplicateResourceException(
                    "Another WarehouseStaff member already uses employeeNumber: " + empNo);
        }

        existing.setEmployeeNumber(empNo);
        existing.setFullName(request.fullName().trim());
        existing.setRole(request.role());
        if (request.password() != null && !request.password().isBlank()) {
            existing.setPasswordHash(passwordEncoder.encode(request.password()));
        }

        return StaffResponse.fromEntity(staffRepository.save(existing));
    }

    @Transactional
    public void deleteStaff(Long id, String activeEmployeeNumber) {
        WarehouseStaff existing = staffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WarehouseStaff not found with id: " + id));

        if (existing.getEmployeeNumber().equalsIgnoreCase(activeEmployeeNumber)) {
            throw new BadRequestException("Active Warehouse Manager cannot delete their own logged-in account.");
        }
        if (stockTransactionRepository.existsByWarehouseStaffId(id)) {
            throw new DuplicateResourceException(
                    "Cannot delete WarehouseStaff '" + existing.getEmployeeNumber()
                            + "' because immutable StockTransaction audit records reference them.");
        }
        staffRepository.delete(existing);
    }
}
