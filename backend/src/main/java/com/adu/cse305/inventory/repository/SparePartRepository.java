/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartRepository.java - Spring Data JPA repository for SparePart catalog, locks, fitment, and occupancy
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
 * Persistence queries for SparePart master catalog search, pessimistic row locks,
 * M:N vehicle fitment & supplier lookups, and aggregated shelf occupancy calculations.
 */
@Repository
public interface SparePartRepository extends JpaRepository<SparePart, Long> {

    boolean existsByPartNumberIgnoreCase(String partNumber);

    boolean existsByPartNumberIgnoreCaseAndIdNot(String partNumber, Long id);

    boolean existsByCategoryId(Long categoryId);

    boolean existsByShelfId(Long shelfId);

    @EntityGraph(attributePaths = {"category", "shelf"})
    Optional<SparePart> findWithAssociationsById(Long id);

    @EntityGraph(attributePaths = {"category", "shelf", "compatibleVehicles"})
    @Query("SELECT sp FROM SparePart sp WHERE sp.id = :id")
    Optional<SparePart> findWithVehiclesById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"category", "shelf", "suppliers"})
    @Query("SELECT sp FROM SparePart sp WHERE sp.id = :id")
    Optional<SparePart> findWithSuppliersById(@Param("id") Long id);

    /**
     * Acquires a pessimistic row-level write lock (SELECT ... FOR UPDATE) on the SparePart row
     * to prevent concurrent OUTBOUND or relocation race conditions (US-05 / US-12 / RSK-01).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sp FROM SparePart sp JOIN FETCH sp.category JOIN FETCH sp.shelf WHERE sp.id = :id")
    Optional<SparePart> findByIdForUpdate(@Param("id") Long id);

    /**
     * Queries SparePart items at or below minimumStockLevel together with linked Suppliers (US-06 & US-11).
     */
    @Query("""
            SELECT DISTINCT sp FROM SparePart sp
            JOIN FETCH sp.category
            JOIN FETCH sp.shelf
            LEFT JOIN FETCH sp.suppliers
            WHERE sp.stockQuantity <= sp.minimumStockLevel
            """)
    List<SparePart> findLowStockParts();

    /**
     * Returns compatible SpareParts with live stockQuantity and shelfCode for a VehicleModel (US-09 / TSK-302a).
     */
    @Query("""
            SELECT sp FROM SparePart sp
            JOIN FETCH sp.category
            JOIN FETCH sp.shelf
            JOIN sp.compatibleVehicles vm
            WHERE vm.id = :vehicleModelId
            ORDER BY sp.partNumber ASC
            """)
    List<SparePart> findCompatiblePartsByVehicleModelId(@Param("vehicleModelId") Long vehicleModelId);

    /**
     * Returns SpareParts supplied by a given Supplier vendor (US-11 / TSK-304a).
     */
    @Query("""
            SELECT sp FROM SparePart sp
            JOIN FETCH sp.category
            JOIN FETCH sp.shelf
            JOIN sp.suppliers s
            WHERE s.id = :supplierId
            ORDER BY sp.partNumber ASC
            """)
    List<SparePart> findPartsBySupplierId(@Param("supplierId") Long supplierId);

    @Query("SELECT COALESCE(SUM(sp.stockQuantity), 0) FROM SparePart sp WHERE sp.shelf.id = :shelfId")
    long sumStockQuantityByShelfId(@Param("shelfId") Long shelfId);

    @Query("SELECT COUNT(sp) FROM SparePart sp WHERE sp.shelf.id = :shelfId")
    long countByShelfId(@Param("shelfId") Long shelfId);

    @Query("SELECT COALESCE(SUM(sp.stockQuantity), 0) FROM SparePart sp WHERE sp.shelf.id = :shelfId AND sp.id <> :excludePartId")
    long sumStockQuantityByShelfIdExcludingPart(
            @Param("shelfId") Long shelfId,
            @Param("excludePartId") Long excludePartId);

    /**
     * Aggregates [shelfId, occupiedUnits, storedPartCount] across all shelves in a single query (US-12 / TSK-305).
     */
    @Query("SELECT sp.shelf.id, COALESCE(SUM(sp.stockQuantity), 0), COUNT(sp.id) FROM SparePart sp GROUP BY sp.shelf.id")
    List<Object[]> summarizeOccupancyByShelf();

    @EntityGraph(attributePaths = {"category", "shelf"})
    @Query("SELECT sp FROM SparePart sp ORDER BY sp.partNumber ASC")
    List<SparePart> findAllCatalogOrdered();

    @EntityGraph(attributePaths = {"category", "shelf"})
    @Query("SELECT sp FROM SparePart sp WHERE sp.category.id = :categoryId ORDER BY sp.partNumber ASC")
    List<SparePart> findByCategoryIdOrdered(@Param("categoryId") Long categoryId);

    @EntityGraph(attributePaths = {"category", "shelf"})
    @Query("""
            SELECT sp FROM SparePart sp
            WHERE LOWER(sp.partNumber) LIKE :queryPattern
               OR LOWER(sp.name) LIKE :queryPattern
               OR LOWER(sp.brand) LIKE :queryPattern
            ORDER BY sp.partNumber ASC
            """)
    List<SparePart> searchByKeywordOrdered(@Param("queryPattern") String queryPattern);

    @EntityGraph(attributePaths = {"category", "shelf"})
    @Query("""
            SELECT sp FROM SparePart sp
            WHERE sp.category.id = :categoryId
              AND (
                    LOWER(sp.partNumber) LIKE :queryPattern
                    OR LOWER(sp.name) LIKE :queryPattern
                    OR LOWER(sp.brand) LIKE :queryPattern
                  )
            ORDER BY sp.partNumber ASC
            """)
    List<SparePart> searchByKeywordAndCategoryOrdered(
            @Param("queryPattern") String queryPattern,
            @Param("categoryId") Long categoryId);
}
