/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: VehicleAndSupplierServiceTest.java - Mockito unit tests for VehicleModelService & SupplierService (US-08..US-11)
 */
package com.adu.cse305.inventory.unit;

import com.adu.cse305.inventory.dto.LowStockAlertResponse;
import com.adu.cse305.inventory.dto.SupplierRequest;
import com.adu.cse305.inventory.dto.SupplierResponse;
import com.adu.cse305.inventory.dto.VehicleModelRequest;
import com.adu.cse305.inventory.dto.VehicleModelResponse;
import com.adu.cse305.inventory.entity.Category;
import com.adu.cse305.inventory.entity.Shelf;
import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.entity.Supplier;
import com.adu.cse305.inventory.entity.VehicleModel;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.repository.SparePartRepository;
import com.adu.cse305.inventory.repository.SupplierRepository;
import com.adu.cse305.inventory.repository.VehicleModelRepository;
import com.adu.cse305.inventory.service.LowStockAlertService;
import com.adu.cse305.inventory.service.SupplierService;
import com.adu.cse305.inventory.service.VehicleModelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Isolates external persistence repositories with Mockito test doubles and verifies
 * valid, invalid, and boundary inputs across US-08, US-09, US-10, and US-11.
 */
@ExtendWith(MockitoExtension.class)
class VehicleAndSupplierServiceTest {

    @Mock
    private VehicleModelRepository vehicleModelRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private SparePartRepository sparePartRepository;

    private VehicleModelService vehicleModelService;
    private SupplierService supplierService;
    private LowStockAlertService lowStockAlertService;

    private Category engineCategory;
    private Shelf shelfA1;

    @BeforeEach
    void setUp() {
        vehicleModelService = new VehicleModelService(vehicleModelRepository, sparePartRepository);
        supplierService = new SupplierService(supplierRepository, sparePartRepository);
        lowStockAlertService = new LowStockAlertService(sparePartRepository);

        engineCategory = new Category("Engine", "Filters & belts");
        engineCategory.setId(1L);
        shelfA1 = new Shelf("A1-S01", "Aisle-01", 100);
        shelfA1.setId(1L);
    }

    @Test
    void vehicleModelServiceEnforcesNormalizedCompositeUniquenessAndYearBoundaries() {
        // Invalid & boundary productionYear checks (1949 invalid, 2101 invalid, blank make/model invalid)
        assertThrows(BadRequestException.class,
                () -> vehicleModelService.createVehicleModel(new VehicleModelRequest("Toyota", "Corolla", 1949)));
        assertThrows(BadRequestException.class,
                () -> vehicleModelService.createVehicleModel(new VehicleModelRequest("Toyota", "Corolla", 2101)));
        assertThrows(BadRequestException.class,
                () -> vehicleModelService.createVehicleModel(new VehicleModelRequest("   ", "Corolla", 2021)));
        assertThrows(BadRequestException.class,
                () -> vehicleModelService.createVehicleModel(new VehicleModelRequest("Toyota", "  ", 2021)));

        when(vehicleModelRepository.save(any(VehicleModel.class))).thenAnswer(inv -> {
            VehicleModel vm = inv.getArgument(0);
            vm.setId(5L);
            return vm;
        });

        // Lower boundary 1950 and upper boundary 2100 are valid
        VehicleModelResponse minYear = vehicleModelService.createVehicleModel(
                new VehicleModelRequest("  Ford ", "  F-100  Pickup ", 1950));
        assertEquals("Ford", minYear.make());
        assertEquals("F-100 Pickup", minYear.modelName());
        assertEquals(1950, minYear.productionYear());

        VehicleModelResponse maxYear = vehicleModelService.createVehicleModel(
                new VehicleModelRequest("Toyota", "Corolla Concept", 2100));
        assertEquals(2100, maxYear.productionYear());

        // Case-folded & whitespace-collapsed duplicate check: "  toyota  " / "COROLLA" / 2021 -> HTTP 409
        when(vehicleModelRepository.existsByNormalizedMakeAndNormalizedModelNameAndProductionYear(
                "toyota", "corolla", 2021)).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> vehicleModelService.createVehicleModel(
                new VehicleModelRequest("   tOyOtA  ", "  COROLLA   ", 2021)));

        VehicleModel stored = new VehicleModel("Toyota", "Corolla", 2021);
        stored.setId(7L);
        when(vehicleModelRepository.findById(7L)).thenReturn(Optional.of(stored));
        when(vehicleModelRepository.existsByNormalizedMakeAndNormalizedModelNameAndProductionYearAndIdNot(
                "honda", "civic", 2022, 7L)).thenReturn(false);

        VehicleModelResponse updated = vehicleModelService.updateVehicleModel(
                7L, new VehicleModelRequest(" Honda ", " Civic ", 2022));
        assertEquals("Honda", updated.make());
        assertEquals("Civic", updated.modelName());
        assertEquals(2022, updated.productionYear());
    }

    @Test
    void vehicleFitmentMatrixPreventsDuplicatePairsAndReturnsLiveStockAndShelf() {
        VehicleModel corolla = new VehicleModel("Toyota", "Corolla", 2021);
        corolla.setId(7L);
        SparePart filterPart = new SparePart(
                "ENG-FLT-01", "Spin-On Oil Filter", "Mann-Filter",
                new BigDecimal("14.90"), 18, 5, engineCategory, shelfA1);
        filterPart.setId(12L);

        when(sparePartRepository.findWithVehiclesById(12L)).thenReturn(Optional.of(filterPart));
        when(vehicleModelRepository.findById(7L)).thenReturn(Optional.of(corolla));
        when(vehicleModelRepository.countCompatiblePartsByVehicleModelId(7L)).thenReturn(1L);

        VehicleModelResponse linked = vehicleModelService.linkSparePartToVehicle(12L, 7L);
        assertEquals(1L, linked.compatiblePartCount());

        // Attempting duplicate M:N pair -> HTTP 409 Conflict
        assertThrows(DuplicateResourceException.class,
                () -> vehicleModelService.linkSparePartToVehicle(12L, 7L));

        when(sparePartRepository.findCompatiblePartsByVehicleModelId(7L)).thenReturn(List.of(filterPart));
        var compatible = vehicleModelService.listCompatiblePartsForVehicle(7L);
        assertEquals(1, compatible.size());
        assertEquals("A1-S01", compatible.get(0).shelfCode());
        assertEquals(18, compatible.get(0).stockQuantity());

        vehicleModelService.unlinkSparePartFromVehicle(12L, 7L);
        // Unlinking again when pair no longer exists -> HTTP 404
        assertThrows(ResourceNotFoundException.class,
                () -> vehicleModelService.unlinkSparePartFromVehicle(12L, 7L));

        vehicleModelService.deleteVehicleModel(7L);
        verify(vehicleModelRepository).delete(corolla);
    }

    @Test
    void supplierServiceValidatesEmailAndPhoneBoundariesAndEnrichesLowStockAlerts() {
        // Invalid emails & phone boundaries
        assertThrows(BadRequestException.class, () -> supplierService.createSupplier(
                new SupplierRequest("Bosch", "+90 212 555 0199", "invalid-email", "Izmir")));
        assertThrows(BadRequestException.class, () -> supplierService.createSupplier(
                new SupplierRequest("Bosch", "12345", "orders@bosch.com", "Izmir"))); // < 7 digits
        assertThrows(BadRequestException.class, () -> supplierService.createSupplier(
                new SupplierRequest("Bosch", "abc-phone-number", "orders@bosch.com", "Izmir")));
        assertThrows(BadRequestException.class, () -> supplierService.createSupplier(
                new SupplierRequest("  ", "+90 212 555 0199", "orders@bosch.com", "Izmir")));

        when(supplierRepository.existsByCompanyNameIgnoreCase("Bosch Auto Parts")).thenReturn(false);
        when(supplierRepository.existsByEmailIgnoreCase("orders@bosch-auto.com")).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> {
            Supplier s = inv.getArgument(0);
            s.setId(3L);
            return s;
        });

        SupplierResponse created = supplierService.createSupplier(new SupplierRequest(
                "  Bosch   Auto Parts ",
                "  +90   212 555-0199 ",
                " Orders@Bosch-Auto.com ",
                " OSB Cad. No:14, Izmir "));
        assertEquals("Bosch Auto Parts", created.companyName());
        assertEquals("+90 212 555-0199", created.phoneNumber());
        assertEquals("orders@bosch-auto.com", created.email());

        // Duplicate company or email -> HTTP 409
        when(supplierRepository.existsByCompanyNameIgnoreCase("Bosch Auto Parts")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> supplierService.createSupplier(
                new SupplierRequest("Bosch Auto Parts", "+90 212 555 0200", "alt@bosch.com", "Izmir")));

        // Link Supplier to low-stock SparePart and verify US-11 low-stock alert enrichment
        Supplier bosch = new Supplier("Bosch Auto Parts", "+90 212 555-0199", "orders@bosch-auto.com", "Izmir");
        bosch.setId(3L);
        Supplier denso = new Supplier("Anatolia Denso Supply", "+90 312 444-0101", "sales@denso-tr.com", "Ankara");
        denso.setId(4L);

        SparePart lowStockPart = new SparePart(
                "ELC-PLG-09", "Iridium Spark Plug", "Bosch",
                new BigDecimal("18.50"), 2, 10, engineCategory, shelfA1);
        lowStockPart.setId(99L);

        when(sparePartRepository.findWithSuppliersById(99L)).thenReturn(Optional.of(lowStockPart));
        when(supplierRepository.findById(3L)).thenReturn(Optional.of(bosch));
        when(supplierRepository.findById(4L)).thenReturn(Optional.of(denso));

        supplierService.linkSupplierToSparePart(99L, 3L);
        supplierService.linkSupplierToSparePart(99L, 4L);
        assertThrows(DuplicateResourceException.class, () -> supplierService.linkSupplierToSparePart(99L, 3L));

        when(sparePartRepository.findLowStockParts()).thenReturn(List.of(lowStockPart));
        List<LowStockAlertResponse> watchlist = lowStockAlertService.getLowStockWatchlist();
        assertEquals(1, watchlist.size());
        assertEquals("CRITICAL", watchlist.get(0).severity());
        assertEquals(2, watchlist.get(0).linkedSuppliers().size());
        assertEquals("Anatolia Denso Supply", watchlist.get(0).linkedSuppliers().get(0).companyName());
        assertEquals("+90 212 555-0199", watchlist.get(0).linkedSuppliers().get(1).phoneNumber());

        supplierService.unlinkSupplierFromSparePart(99L, 3L);
        assertThrows(ResourceNotFoundException.class, () -> supplierService.unlinkSupplierFromSparePart(99L, 3L));
    }
}
