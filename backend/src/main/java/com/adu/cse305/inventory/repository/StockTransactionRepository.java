/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransactionRepository.java - JPA Specification repository for append-only StockTransaction audit log (US-05, US-07)
 */
package com.adu.cse305.inventory.repository;

import com.adu.cse305.inventory.entity.StockTransaction;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Provides uniqueness checks, FK protection queries, and dynamic Specification-based
 * chronological audit log queries free of untyped NULL parameters in PostgreSQL 15 (TSK-201a, TSK-205).
 */
@Repository
public interface StockTransactionRepository
        extends JpaRepository<StockTransaction, Long>, JpaSpecificationExecutor<StockTransaction> {

    /** Checks case-insensitive uniqueness of transactionNumber before recording. */
    boolean existsByTransactionNumberIgnoreCase(String transactionNumber);

    /** Checks whether a SparePart is referenced by any immutable StockTransaction before deletion. */
    boolean existsBySparePartId(Long sparePartId);

    /** Checks whether a WarehouseStaff member recorded any StockTransaction before deletion. */
    boolean existsByWarehouseStaffId(Long warehouseStaffId);

    /** Loads a StockTransaction along with its associated SparePart and WarehouseStaff records. */
    @EntityGraph(attributePaths = {"sparePart", "sparePart.category", "sparePart.shelf", "warehouseStaff"})
    Optional<StockTransaction> findWithDetailsById(Long id);

    /**
     * Eagerly fetches SparePart, Category, Shelf, and WarehouseStaff for Specification audit queries
     * to prevent N+1 queries while sorting newest-first (US-07 BDD #1).
     */
    @Override
    @NonNull
    @EntityGraph(attributePaths = {"sparePart", "sparePart.category", "sparePart.shelf", "warehouseStaff"})
    List<StockTransaction> findAll(@Nullable Specification<StockTransaction> spec, @NonNull Sort sort);
}
