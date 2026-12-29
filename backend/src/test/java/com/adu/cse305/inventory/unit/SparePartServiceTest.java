/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartServiceTest.java - Unit tests for SparePart CRUD, search, capacity overflow, and US-12 relocation
 */
package com.adu.cse305.inventory.unit;

import com.adu.cse305.inventory.dto.PartRelocationRequest;
import com.adu.cse305.inventory.dto.PartRelocationResponse;
import com.adu.cse305.inventory.dto.SparePartRequest;
import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.entity.Category;
import com.adu.cse305.inventory.entity.Shelf;
import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.exception.ShelfCapacityOverflowException;
import com.adu.cse305.inventory.repository.CategoryRepository;
import com.adu.cse305.inventory.repository.ShelfRepository;
import com.adu.cse305.inventory.repository.SparePartRepository;
import com.adu.cse305.inventory.repository.StockTransactionRepository;
import com.adu.cse305.inventory.service.SparePartService;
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
 * Verifies US-04 & US-12 unit-level behavior: partNumber uniqueness (HTTP 409),
 * remaining shelf capacity boundaries (HTTP 422), catalog search branches, and shelf relocation.
 */
@ExtendWith(MockitoExtension.class)
class SparePartServiceTest {

    @Mock
    private SparePartRepository sparePartRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ShelfRepository shelfRepository;
    @Mock
    private StockTransactionRepository stockTransactionRepository;

    private SparePartService sparePartService;
    private Category brakingCategory;
    private Shelf shelfA1;
    private Shelf shelfB2;

    @BeforeEach
    void setUp() {
        sparePartService = new SparePartService(
                sparePartRepository, categoryRepository, shelfRepository, stockTransactionRepository);
        brakingCategory = new Category("Braking", "Brake discs and pads");
        brakingCategory.setId(1L);
        shelfA1 = new Shelf("A1-S01", "Aisle-01", 50);
        shelfA1.setId(2L);
        shelfB2 = new Shelf("B2-S04", "Aisle-02", 40);
        shelfB2.setId(3L);
    }

    @Test
    void registerSparePartSucceedsWithinRemainingCapacityAndRejectsOverflowOrDuplicate() {
        when(sparePartRepository.existsByPartNumberIgnoreCase("BRK-100")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(brakingCategory));
        when(shelfRepository.findById(2L)).thenReturn(Optional.of(shelfA1));
        when(sparePartRepository.sumStockQuantityByShelfId(2L)).thenReturn(30L);
        when(sparePartRepository.save(any(SparePart.class))).thenAnswer(inv -> {
            SparePart sp = inv.getArgument(0);
            sp.setId(11L);
            return sp;
        });

        // Boundary value: remaining capacity is 50 - 30 = 20; requesting 20 fits exactly
        SparePartResponse registered = sparePartService.registerSparePart(new SparePartRequest(
                " BRK-100 ", "Front Brake Rotor", "Brembo",
                new BigDecimal("85.50"), 20, 5, 1L, 2L));
        assertEquals("BRK-100", registered.partNumber());
        assertEquals("Braking", registered.categoryName());
        assertEquals("A1-S01", registered.shelfCode());

        // Boundary overflow: requesting 21 when remaining capacity is 20 triggers HTTP 422
        assertThrows(ShelfCapacityOverflowException.class, () -> sparePartService.registerSparePart(
                new SparePartRequest("BRK-101", "Rear Brake Rotor", "Brembo",
                        new BigDecimal("79.00"), 21, 5, 1L, 2L)));

        // Duplicate partNumber triggers HTTP 409
        when(sparePartRepository.existsByPartNumberIgnoreCase("BRK-100")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> sparePartService.registerSparePart(
                new SparePartRequest("BRK-100", "Duplicate Rotor", "Brembo",
                        new BigDecimal("79.00"), 5, 2, 1L, 2L)));
    }

    @Test
    void updateSearchAndDeleteSparePartEnforceAssociationsAndCapacity() {
        SparePart stored = new SparePart(
                "BRK-100", "Front Rotor", "Brembo",
                new BigDecimal("85.50"), 15, 5, brakingCategory, shelfA1);
        stored.setId(11L);

        when(sparePartRepository.findWithAssociationsById(11L)).thenReturn(Optional.of(stored));
        when(sparePartRepository.existsByPartNumberIgnoreCaseAndIdNot("BRK-100", 11L)).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(brakingCategory));
        when(shelfRepository.findById(2L)).thenReturn(Optional.of(shelfA1));
        when(sparePartRepository.sumStockQuantityByShelfIdExcludingPart(2L, 11L)).thenReturn(40L);
        when(sparePartRepository.save(any(SparePart.class))).thenAnswer(inv -> inv.getArgument(0));

        // Remaining capacity excluding part #11 is 50 - 40 = 10; requesting 12 overflows
        assertThrows(ShelfCapacityOverflowException.class, () -> sparePartService.updateSparePart(
                11L, new SparePartRequest("BRK-100", "Front Rotor V2", "Brembo",
                        new BigDecimal("88.00"), 12, 4, 1L, 2L)));

        // Exact boundary: requesting 10 fits within remaining capacity
        SparePartResponse updated = sparePartService.updateSparePart(
                11L, new SparePartRequest("BRK-100", "Front Rotor V2", "Brembo",
                        new BigDecimal("88.00"), 10, 4, 1L, 2L));
        assertEquals("Front Rotor V2", updated.name());
        assertEquals(10, updated.stockQuantity());

        when(sparePartRepository.searchByKeywordAndCategoryOrdered("%brembo%", 1L)).thenReturn(List.of(stored));
        when(sparePartRepository.searchByKeywordOrdered("%rotor%")).thenReturn(List.of(stored));
        when(sparePartRepository.findByCategoryIdOrdered(1L)).thenReturn(List.of(stored));
        when(sparePartRepository.findAllCatalogOrdered()).thenReturn(List.of(stored));

        assertEquals(1, sparePartService.searchCatalog(" Brembo ", 1L).size());
        assertEquals(1, sparePartService.searchCatalog("rotor", null).size());
        assertEquals(1, sparePartService.searchCatalog(null, 1L).size());
        assertEquals(1, sparePartService.searchCatalog("  ", null).size());

        when(sparePartRepository.findById(11L)).thenReturn(Optional.of(stored));
        when(stockTransactionRepository.existsBySparePartId(11L)).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> sparePartService.deleteSparePart(11L));

        when(stockTransactionRepository.existsBySparePartId(11L)).thenReturn(false);
        sparePartService.deleteSparePart(11L);
        verify(sparePartRepository).delete(stored);

        when(sparePartRepository.findWithAssociationsById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> sparePartService.getSparePartById(999L));
    }

    @Test
    void relocateSparePartEnforcesCapacityBoundaryAndPreservesOriginalShelfOnOverflow() {
        SparePart stored = new SparePart(
                "SUS-200", "Gas Strut Assembly", "KYB",
                new BigDecimal("112.00"), 15, 4, brakingCategory, shelfA1);
        stored.setId(22L);

        assertThrows(BadRequestException.class, () -> sparePartService.relocateSparePart(22L, null));
        assertThrows(BadRequestException.class,
                () -> sparePartService.relocateSparePart(22L, new PartRelocationRequest(null)));

        when(sparePartRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(stored));

        // Relocating onto current shelf -> HTTP 400
        assertThrows(BadRequestException.class,
                () -> sparePartService.relocateSparePart(22L, new PartRelocationRequest(2L)));

        // Overflow boundary: shelfB2 capacity 40, occupied 26 -> remaining 14 < part stockQuantity 15 -> HTTP 422
        when(shelfRepository.findById(3L)).thenReturn(Optional.of(shelfB2));
        when(sparePartRepository.sumStockQuantityByShelfId(3L)).thenReturn(26L);
        assertThrows(ShelfCapacityOverflowException.class,
                () -> sparePartService.relocateSparePart(22L, new PartRelocationRequest(3L)));
        assertEquals("A1-S01", stored.getShelf().getShelfCode(), "Original shelf link must remain unchanged on 422");

        // Exact boundary: shelfB2 occupied 25 -> remaining 15 == part stockQuantity 15 -> 100.0% occupancy
        when(sparePartRepository.sumStockQuantityByShelfId(3L)).thenReturn(25L);
        when(sparePartRepository.save(any(SparePart.class))).thenAnswer(inv -> inv.getArgument(0));

        PartRelocationResponse moved = sparePartService.relocateSparePart(22L, new PartRelocationRequest(3L));
        assertEquals("A1-S01", moved.sourceShelfCode());
        assertEquals("B2-S04", moved.targetShelfCode());
        assertEquals(15, moved.movedStockQuantity());
        assertEquals(100.0, moved.targetShelfOccupancyPercentage());
        assertEquals("B2-S04", stored.getShelf().getShelfCode());
    }
}
