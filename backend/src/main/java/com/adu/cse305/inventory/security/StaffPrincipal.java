/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: StaffPrincipal.java - Spring Security UserDetails adapter for authenticated WarehouseStaff (US-01)
 */
package com.adu.cse305.inventory.security;

import com.adu.cse305.inventory.entity.Role;
import com.adu.cse305.inventory.entity.WarehouseStaff;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Bridges WarehouseStaff domain entity with Spring Security's role-based GrantedAuthority model.
 */
public class StaffPrincipal implements UserDetails {

    private final Long id;
    private final String employeeNumber;
    private final String fullName;
    private final Role role;
    private final String passwordHash;

    public StaffPrincipal(Long id, String employeeNumber, String fullName, Role role, String passwordHash) {
        this.id = id;
        this.employeeNumber = employeeNumber;
        this.fullName = fullName;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    public static StaffPrincipal fromEntity(WarehouseStaff staff) {
        return new StaffPrincipal(
                staff.getId(),
                staff.getEmployeeNumber(),
                staff.getFullName(),
                staff.getRole(),
                staff.getPasswordHash()
        );
    }

    public Long getId() {
        return id;
    }

    public String getEmployeeNumber() {
        return employeeNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return employeeNumber;
    }
}
