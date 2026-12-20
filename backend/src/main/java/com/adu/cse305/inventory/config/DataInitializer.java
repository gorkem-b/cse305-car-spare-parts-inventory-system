/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: DataInitializer.java - Seeds default Warehouse Manager account on application startup (US-01)
 */
package com.adu.cse305.inventory.config;

import com.adu.cse305.inventory.entity.Role;
import com.adu.cse305.inventory.entity.WarehouseStaff;
import com.adu.cse305.inventory.repository.WarehouseStaffRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Ensures an initial Warehouse Manager account exists on startup so authentication,
 * staff registration, and UI verification work immediately out-of-the-box.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final WarehouseStaffRepository warehouseStaffRepository;
    private final PasswordEncoder passwordEncoder;
    private final String managerEmployeeNumber;
    private final String managerFullName;
    private final String managerPassword;

    public DataInitializer(
            WarehouseStaffRepository warehouseStaffRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.manager-employee-number:EMP-001}") String managerEmployeeNumber,
            @Value("${app.seed.manager-full-name:System Warehouse Manager}") String managerFullName,
            @Value("${app.seed.manager-password:Manager@123}") String managerPassword) {
        this.warehouseStaffRepository = warehouseStaffRepository;
        this.passwordEncoder = passwordEncoder;
        this.managerEmployeeNumber = managerEmployeeNumber;
        this.managerFullName = managerFullName;
        this.managerPassword = managerPassword;
    }

    @Override
    public void run(String... args) {
        if (!warehouseStaffRepository.existsByEmployeeNumberIgnoreCase(managerEmployeeNumber)) {
            WarehouseStaff manager = new WarehouseStaff(
                    managerEmployeeNumber,
                    managerFullName,
                    Role.WAREHOUSE_MANAGER,
                    passwordEncoder.encode(managerPassword)
            );
            warehouseStaffRepository.save(manager);
            log.info("Seeded default Warehouse Manager account: employeeNumber={}", managerEmployeeNumber);
        }
    }
}
