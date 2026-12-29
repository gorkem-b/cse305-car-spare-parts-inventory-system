/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: CategoryAndShelfServiceTest.java - Unit tests for Category (US-02), Shelf (US-03), and Occupancy % (US-12)
 */
package com.adu.cse305.inventory.unit;

import com.adu.cse305.inventory.dto.CategoryRequest;
import com.adu.cse305.inventory.dto.CategoryResponse;
import com.adu.cse305.inventory.dto.ShelfRequest;
import com.adu.cse305.inventory.dto.ShelfResponse;
import com.adu.cse305.inventory.entity.Category;
import com.adu.cse305.inventory.entity.Shelf;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.exception.ShelfCapacityOverflowException;
import com.adu.cse305.inventory.repository.CategoryRepository;
import com.adu.cse305.inventory.repository.ShelfRepository;
import com.adu.cse305.inventory.repository.SparePartRepository;
import com.adu.cse305.inventory.service.CategoryService;
import com.adu.cse305.inventory.service.ShelfService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies US-02 case-insensitive Category uniqueness (HTTP 409),
 * US-03 Shelf positive-capacity & duplicate shelfCode rules (HTTP 400),
 * and US-12 live Shelf occupancy percentage calculation.
 */
@ExtendWith(MockitoExtension.class)
class CategoryAndShelfServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ShelfRepository shelfRepository;
    @Mock
    private SparePartRepository sparePartRepository;

    private CategoryService categoryService;
    private ShelfService shelfService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryRepository, sparePartRepository);
        shelfService = new ShelfService(shelfRepository, sparePartRepository);
    }

    @Test
    void categoryServiceEnforcesCaseInsensitiveUniquenessAndReferentialIntegrity() {
        when(categoryRepository.existsByCategoryNameIgnoreCase("Engine Components")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CategoryResponse created = categoryService.createCategory(
                new CategoryRequest(" Engine Components ", "Pistons, gaskets, timing belts"));
        assertEquals("Engine Components", created.categoryName());

        when(categoryRepository.existsByCategoryNameIgnoreCase("engine components")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> categoryService.createCategory(
                new CategoryRequest("engine components", "Duplicate lowercase category")));

        Category stored = new Category("Engine Components", "Original");
        stored.setId(1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(stored));
        when(categoryRepository.existsByCategoryNameIgnoreCaseAndIdNot("Suspension", 1L)).thenReturn(false);

        CategoryResponse updated = categoryService.updateCategory(1L, new CategoryRequest("Suspension", "Shocks"));
        assertEquals("Suspension", updated.categoryName());

        when(sparePartRepository.existsByCategoryId(1L)).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> categoryService.deleteCategory(1L));

        when(sparePartRepository.existsByCategoryId(1L)).thenReturn(false);
        categoryService.deleteCategory(1L);
        verify(categoryRepository).delete(stored);
    }

    @Test
    void shelfServiceEnforcesPositiveCapacityDuplicateGuardsAndOccupancyPercentages() {
        assertThrows(BadRequestException.class,
                () -> shelfService.createShelf(new ShelfRequest("A1-S01", "Aisle-01", 0)));
        assertThrows(BadRequestException.class,
                () -> shelfService.createShelf(new ShelfRequest("A1-S01", "Aisle-01", -15)));

        when(shelfRepository.existsByShelfCodeIgnoreCase("A1-S01")).thenReturn(true);
        assertThrows(BadRequestException.class,
                () -> shelfService.createShelf(new ShelfRequest("A1-S01", "Aisle-01", 80)));

        when(shelfRepository.existsByShelfCodeIgnoreCase("A2-S05")).thenReturn(false);
        when(shelfRepository.save(any(Shelf.class))).thenAnswer(inv -> {
            Shelf s = inv.getArgument(0);
            s.setId(3L);
            return s;
        });

        ShelfResponse saved = shelfService.createShelf(new ShelfRequest(" A2-S05 ", " Aisle-02 ", 120));
        assertEquals("A2-S05", saved.shelfCode());
        assertEquals("Aisle-02", saved.aisleNumber());
        assertEquals(120, saved.capacity());
        assertEquals(0.0, saved.occupancyPercentage());

        Shelf existing = new Shelf("A2-S05", "Aisle-02", 120);
        existing.setId(3L);
        when(shelfRepository.findByAisleNumberIgnoreCaseOrderByShelfCodeAsc("Aisle-02"))
                .thenReturn(List.of(existing));
        when(sparePartRepository.summarizeOccupancyByShelf())
                .thenReturn(Collections.singletonList(new Object[]{3L, 50L, 2L}));

        List<ShelfResponse> listed = shelfService.listShelves("Aisle-02");
        assertEquals(1, listed.size());
        assertEquals(50L, listed.get(0).occupiedUnits());
        assertEquals(70L, listed.get(0).remainingCapacity());
        assertEquals(41.67, listed.get(0).occupancyPercentage());
        assertEquals(2L, listed.get(0).storedPartCount());

        when(shelfRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(shelfRepository.existsByShelfCodeIgnoreCaseAndIdNot("A2-S05", 3L)).thenReturn(false);
        when(sparePartRepository.sumStockQuantityByShelfId(3L)).thenReturn(50L);
        when(sparePartRepository.countByShelfId(3L)).thenReturn(2L);

        assertThrows(ShelfCapacityOverflowException.class,
                () -> shelfService.updateShelf(3L, new ShelfRequest("A2-S05", "Aisle-02", 40)));

        // Exact boundary resize: capacity == occupiedUnits (50 == 50 -> 100.0%)
        ShelfResponse resized = shelfService.updateShelf(3L, new ShelfRequest("A2-S05", "Aisle-02", 50));
        assertEquals(50, resized.capacity());
        assertEquals(100.0, resized.occupancyPercentage());

        ShelfResponse fetched = shelfService.getShelfById(3L);
        assertEquals(100.0, fetched.occupancyPercentage());

        when(shelfRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> shelfService.getShelfById(404L));
    }
}
