/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartRepository.java - Spring Data JPA repository for SparePart search & shelf capacity sums (TSK-107a/b)
 */
package com.adu.cse305.inventory.repository;

import com.adu.cse305.inventory.entity.SparePart;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Persistence queries for SparePart master catalog search, FK referential checks,
 * and aggregated stockQuantity calculations per Shelf to enforce capacity limits (US-04).
 */
@Repository
public interface SparePartRepository extends JpaRepository<SparePart, Long> {

    /** Checks whether a partNumber is already registered (case-insensitive). */
    boolean existsByPartNumberIgnoreCase(String partNumber);

    /** Checks whether another SparePart already uses the given partNumber on update. */
    boolean existsByPartNumberIgnoreCaseAndIdNot(String partNumber, Long id);

    /** Checks whether any SparePart references a Category before deletion. */
    boolean existsByCategoryId(Long categoryId);

    /** Checks whether any SparePart references a Shelf before deletion. */
    boolean existsByShelfId(Long shelfId);

    /** Loads a SparePart with its Category and Shelf associations eagerly fetched. */
    @EntityGraph(attributePaths = {"category", "shelf"})
    Optional<SparePart> findWithAssociationsById(Long id);

    /**
     * Acquires a pessimistic row-level write lock (SELECT ... FOR UPDATE) on the SparePart row
     * to prevent concurrent OUTBOUND race conditions driving stockQuantity negative (US-05 / TSK-201b / RSK-01).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sp FROM SparePart sp JOIN FETCH sp.category JOIN FETCH sp.shelf WHERE sp.id = :id")
    Optional<SparePart> findByIdForUpdate(@Param("id") Long id);

    /**
     * Queries SparePart items at or below minimumStockLevel, sorted by shortage severity descending
     * (minimumStockLevel - stockQuantity DESC), then current stockQuantity ASC (US-06 / TSK-203).
     */
    @Query("""
            SELECT sp FROM SparePart sp
            JOIN FETCH sp.category
            JOIN FETCH sp.shelf
            WHERE sp.stockQuantity <= sp.minimumStockLevel
            ORDER BY (sp.minimumStockLevel - sp.stockQuantity) DESC, sp.stockQuantity ASC, sp.partNumber ASC
            """)
    List<SparePart> findLowStockParts();

    /**
     * Computes total stockQuantity currently stored on a target Shelf.
     * Used to validate remaining shelf capacity: shelf.capacity - currentStock >= newStockQuantity.
     */
    @Query("SELECT COALESCE(SUM(sp.stockQuantity), 0) FROM SparePart sp WHERE sp.shelf.id = :shelfId")
    long sumStockQuantityByShelfId(@Param("shelfId") Long shelfId);

    /**
     * Computes total stockQuantity stored on a Shelf excluding a specific SparePart being updated.
     */
    @Query("SELECT COALESCE(SUM(sp.stockQuantity), 0) FROM SparePart sp WHERE sp.shelf.id = :shelfId AND sp.id <> :excludePartId")
    long sumStockQuantityByShelfIdExcludingPart(
            @Param("shelfId") Long shelfId,
            @Param("excludePartId") Long excludePartId);

    /**
     * Searches catalog items by optional keyword (matching partNumber, name, or brand case-insensitively)
     * and optional categoryId filter (US-04 REST Contract).
     */
    @EntityGraph(attributePaths = {"category", "shelf"})
    @Query("""
            SELECT sp FROM SparePart sp
            WHERE (:categoryId IS NULL OR sp.category.id = :categoryId)
              AND (
                    :queryPattern IS NULL
                    OR LOWER(sp.partNumber) LIKE :queryPattern
                    OR LOWER(sp.name) LIKE :queryPattern
                    OR LOWER(sp.brand) LIKE :queryPattern
                  )
            ORDER BY sp.partNumber ASC
            """)
    List<SparePart> searchCatalog(
            @Param("queryPattern") String queryPattern,
            @Param("categoryId") Long categoryId);
}
