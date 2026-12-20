/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: StaffUserDetailsService.java - Loads WarehouseStaff credentials by employeeNumber for Spring Security
 */
package com.adu.cse305.inventory.security;

import com.adu.cse305.inventory.entity.WarehouseStaff;
import com.adu.cse305.inventory.repository.WarehouseStaffRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Resolves WarehouseStaff records by employeeNumber during login and JWT Bearer verification.
 */
@Service
public class StaffUserDetailsService implements UserDetailsService {

    private final WarehouseStaffRepository warehouseStaffRepository;

    public StaffUserDetailsService(WarehouseStaffRepository warehouseStaffRepository) {
        this.warehouseStaffRepository = warehouseStaffRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String employeeNumber) throws UsernameNotFoundException {
        WarehouseStaff staff = warehouseStaffRepository.findByEmployeeNumberIgnoreCase(employeeNumber)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "WarehouseStaff not found with employeeNumber: " + employeeNumber));
        return StaffPrincipal.fromEntity(staff);
    }
}
