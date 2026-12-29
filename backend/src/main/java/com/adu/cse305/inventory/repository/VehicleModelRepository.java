/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: VehicleModelRepository.java - JPA repository for normalized VehicleModel catalog queries (US-08 / TSK-301a)
 */
package com.adu.cse305.inventory.repository;

import com.adu.cse305.inventory.entity.VehicleModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Persistence queries enforcing normalized (make, modelName, productionYear) composite uniqueness
 * and keyword filtering without nullable SQL parameters.
 */
@Repository
public interface VehicleModelRepository extends JpaRepository<VehicleModel, Long> {

    boolean existsByNormalizedMakeAndNormalizedModelNameAndProductionYear(
            String normalizedMake,
            String normalizedModelName,
            Integer productionYear);

    boolean existsByNormalizedMakeAndNormalizedModelNameAndProductionYearAndIdNot(
            String normalizedMake,
            String normalizedModelName,
            Integer productionYear,
            Long id);

    List<VehicleModel> findAllByOrderByMakeAscModelNameAscProductionYearDesc();

    @Query("""
            SELECT vm FROM VehicleModel vm
            WHERE vm.normalizedMake LIKE :pattern
               OR vm.normalizedModelName LIKE :pattern
               OR CAST(vm.productionYear AS string) LIKE :pattern
            ORDER BY vm.make ASC, vm.modelName ASC, vm.productionYear DESC
            """)
    List<VehicleModel> searchByKeyword(@Param("pattern") String pattern);

    @Query("""
            SELECT vm FROM VehicleModel vm
            JOIN vm.compatibleParts sp
            WHERE sp.id = :sparePartId
            ORDER BY vm.make ASC, vm.modelName ASC, vm.productionYear DESC
            """)
    List<VehicleModel> findCompatibleVehiclesBySparePartId(@Param("sparePartId") Long sparePartId);

    @Query("SELECT COUNT(sp) FROM SparePart sp JOIN sp.compatibleVehicles vm WHERE vm.id = :vehicleModelId")
    long countCompatiblePartsByVehicleModelId(@Param("vehicleModelId") Long vehicleModelId);
}
