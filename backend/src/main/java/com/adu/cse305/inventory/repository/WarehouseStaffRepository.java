/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: WarehouseStaffRepository.java - Spring Data JPA repository for WarehouseStaff (TSK-101)
 */
package com.adu.cse305.inventory.repository;

import com.adu.cse305.inventory.entity.WarehouseStaff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Persistence queries for WarehouseStaff authentication and uniqueness validation.
 */
@Repository
public interface WarehouseStaffRepository extends JpaRepository<WarehouseStaff, Long> {

    /** Finds a warehouse staff record by case-insensitive employeeNumber. */
    Optional<WarehouseStaff> findByEmployeeNumberIgnoreCase(String employeeNumber);

    /** Checks whether an employeeNumber already exists (case-insensitive). */
    boolean existsByEmployeeNumberIgnoreCase(String employeeNumber);

    /** Checks whether another staff member already owns the given employeeNumber on update. */
    boolean existsByEmployeeNumberIgnoreCaseAndIdNot(String employeeNumber, Long id);

    /** Lists all staff accounts ordered alphabetically by employeeNumber. */
    List<WarehouseStaff> findAllByOrderByEmployeeNumberAsc();
}
