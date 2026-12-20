/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartServiceTest.java - Unit tests for SparePart registration, search, and HTTP 422 capacity overflow (TSK-107b)
 */
package com.adu.cse305.inventory.unit;

import com.adu.cse305.inventory.dto.SparePartRequest;
import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.entity.Category;
import com.adu.cse305.inventory.entity.Shelf;
import com.adu.cse305.inventory.entity.SparePart;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Verifies US-04 unit-level behavior: partNumber uniqueness (HTTP 409),
 * remaining shelf capacity check (HTTP 422), and keyword/category search.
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

    @BeforeEach
    void setUp() {
        sparePartService = new SparePartService(
                sparePartRepository, categoryRepository, shelfRepository, stockTransactionRepository);
        brakingCategory = new Category("Braking", "Brake discs and pads");
        brakingCategory.setId(1L);
        shelfA1 = new Shelf("A1-S01", "Aisle-01", 50);
        shelfA1.setId(2L);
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

        // Remaining capacity is 50 - 30 = 20; requesting 20 fits exactly
        SparePartResponse registered = sparePartService.registerSparePart(new SparePartRequest(
                " BRK-100 ", "Front Brake Rotor", "Brembo",
                new BigDecimal("85.50"), 20, 5, 1L, 2L));
        assertEquals("BRK-100", registered.partNumber());
        assertEquals("Braking", registered.categoryName());
        assertEquals("A1-S01", registered.shelfCode());

        // Requesting 21 when remaining capacity is 20 triggers ShelfCapacityOverflowException (HTTP 422)
        assertThrows(ShelfCapacityOverflowException.class, () -> sparePartService.registerSparePart(
                new SparePartRequest("BRK-101", "Rear Brake Rotor", "Brembo",
                        new BigDecimal("79.00"), 21, 5, 1L, 2L)));

        // Duplicate partNumber triggers DuplicateResourceException (HTTP 409)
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

        // Requesting 10 fits within remaining capacity
        SparePartResponse updated = sparePartService.updateSparePart(
                11L, new SparePartRequest("BRK-100", "Front Rotor V2", "Brembo",
                        new BigDecimal("88.00"), 10, 4, 1L, 2L));
        assertEquals("Front Rotor V2", updated.name());
        assertEquals(10, updated.stockQuantity());

        when(sparePartRepository.searchCatalog("%brembo%", 1L)).thenReturn(List.of(stored));
        assertEquals(1, sparePartService.searchCatalog(" Brembo ", 1L).size());

        when(sparePartRepository.findById(11L)).thenReturn(Optional.of(stored));
        sparePartService.deleteSparePart(11L);
        verify(sparePartRepository).delete(stored);

        when(sparePartRepository.findWithAssociationsById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> sparePartService.getSparePartById(999L));
    }
}
