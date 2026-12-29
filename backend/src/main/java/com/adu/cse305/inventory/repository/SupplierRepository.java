/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SupplierRepository.java - JPA repository for Supplier directory & M:N part sourcing (US-10, US-11)
 */
package com.adu.cse305.inventory.repository;

import com.adu.cse305.inventory.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Persistence queries for Supplier CRUD validation and vendor-to-part M:N sourcing lookups.
 */
@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    boolean existsByCompanyNameIgnoreCase(String companyName);

    boolean existsByCompanyNameIgnoreCaseAndIdNot(String companyName, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<Supplier> findAllByOrderByCompanyNameAsc();

    @Query("""
            SELECT s FROM Supplier s
            WHERE LOWER(s.companyName) LIKE :pattern
               OR LOWER(s.email) LIKE :pattern
               OR LOWER(s.phoneNumber) LIKE :pattern
               OR LOWER(s.address) LIKE :pattern
            ORDER BY s.companyName ASC
            """)
    List<Supplier> searchByKeyword(@Param("pattern") String pattern);

    @Query("""
            SELECT s FROM Supplier s
            JOIN s.suppliedParts sp
            WHERE sp.id = :sparePartId
            ORDER BY s.companyName ASC
            """)
    List<Supplier> findSuppliersBySparePartId(@Param("sparePartId") Long sparePartId);

    @Query("SELECT COUNT(sp) FROM SparePart sp JOIN sp.suppliers s WHERE s.id = :supplierId")
    long countSuppliedPartsBySupplierId(@Param("supplierId") Long supplierId);
}
