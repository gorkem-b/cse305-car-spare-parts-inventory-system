/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartService.java - Master SparePart registration, search, and HTTP 422 shelf capacity guards (US-04)
 */
package com.adu.cse305.inventory.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Implements SparePart master catalog CRUD, keyword/category search, mandatory 1:1..* links
 * to Category and Shelf, and remaining shelf capacity overflow rejection (HTTP 422).
 */
@Service
public class SparePartService {

    private final SparePartRepository sparePartRepository;
    private final CategoryRepository categoryRepository;
    private final ShelfRepository shelfRepository;
    private final StockTransactionRepository stockTransactionRepository;

    public SparePartService(
            SparePartRepository sparePartRepository,
            CategoryRepository categoryRepository,
            ShelfRepository shelfRepository,
            StockTransactionRepository stockTransactionRepository) {
        this.sparePartRepository = sparePartRepository;
        this.categoryRepository = categoryRepository;
        this.shelfRepository = shelfRepository;
        this.stockTransactionRepository = stockTransactionRepository;
    }

    @Transactional(readOnly = true)
    public List<SparePartResponse> searchCatalog(String query, Long categoryId) {
        String normalizedPattern = (query != null && !query.isBlank())
                ? "%" + query.trim().toLowerCase(Locale.ROOT) + "%"
                : null;
        return sparePartRepository.searchCatalog(normalizedPattern, categoryId).stream()
                .map(SparePartResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public SparePartResponse getSparePartById(Long id) {
        SparePart part = sparePartRepository.findWithAssociationsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + id));
        return SparePartResponse.fromEntity(part);
    }

    @Transactional
    public SparePartResponse registerSparePart(SparePartRequest request) {
        String trimmedPartNo = request.partNumber().trim();
        if (sparePartRepository.existsByPartNumberIgnoreCase(trimmedPartNo)) {
            throw new DuplicateResourceException("SparePart already exists with partNumber: " + trimmedPartNo);
        }

        Category category = resolveCategory(request.categoryId());
        Shelf targetShelf = resolveShelf(request.shelfId());

        long usedStockOnShelf = sparePartRepository.sumStockQuantityByShelfId(targetShelf.getId());
        enforceRemainingShelfCapacity(targetShelf, usedStockOnShelf, request.stockQuantity());

        SparePart created = new SparePart(
                trimmedPartNo,
                request.name().trim(),
                request.brand().trim(),
                request.unitPrice(),
                request.stockQuantity(),
                request.minimumStockLevel(),
                category,
                targetShelf
        );
        return SparePartResponse.fromEntity(sparePartRepository.save(created));
    }

    @Transactional
    public SparePartResponse updateSparePart(Long id, SparePartRequest request) {
        SparePart existing = sparePartRepository.findWithAssociationsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + id));

        String trimmedPartNo = request.partNumber().trim();
        if (sparePartRepository.existsByPartNumberIgnoreCaseAndIdNot(trimmedPartNo, id)) {
            throw new DuplicateResourceException("Another SparePart already uses partNumber: " + trimmedPartNo);
        }

        Category category = resolveCategory(request.categoryId());
        Shelf targetShelf = resolveShelf(request.shelfId());

        long usedByOtherParts = sparePartRepository.sumStockQuantityByShelfIdExcludingPart(targetShelf.getId(), id);
        enforceRemainingShelfCapacity(targetShelf, usedByOtherParts, request.stockQuantity());

        existing.setPartNumber(trimmedPartNo);
        existing.setName(request.name().trim());
        existing.setBrand(request.brand().trim());
        existing.setUnitPrice(request.unitPrice());
        existing.setStockQuantity(request.stockQuantity());
        existing.setMinimumStockLevel(request.minimumStockLevel());
        existing.setCategory(category);
        existing.setShelf(targetShelf);

        return SparePartResponse.fromEntity(sparePartRepository.save(existing));
    }

    @Transactional
    public void deleteSparePart(Long id) {
        SparePart existing = sparePartRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + id));
        if (stockTransactionRepository.existsBySparePartId(id)) {
            throw new DuplicateResourceException(
                    "Cannot delete SparePart '" + existing.getPartNumber()
                            + "' because immutable StockTransaction audit records reference it.");
        }
        sparePartRepository.delete(existing);
    }

    private Category resolveCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
    }

    private Shelf resolveShelf(Long shelfId) {
        return shelfRepository.findById(shelfId)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found with id: " + shelfId));
    }

    /**
     * Enforces US-04 BDD Criterion #2:
     * shelf.capacity - SUM(existing stockQuantity on shelf) >= new stockQuantity;
     * rejects capacity overflow with HTTP 422 Unprocessable Entity.
     */
    private void enforceRemainingShelfCapacity(Shelf shelf, long alreadyUsedUnits, int requestedUnits) {
        long remainingCapacity = shelf.getCapacity() - alreadyUsedUnits;
        if (requestedUnits > remainingCapacity) {
            throw new ShelfCapacityOverflowException(
                    "Shelf capacity overflow on '" + shelf.getShelfCode() + "': remaining capacity is "
                            + remainingCapacity + " units (capacity " + shelf.getCapacity()
                            + ", occupied " + alreadyUsedUnits + "), which is less than requested stockQuantity of "
                            + requestedUnits + ".");
        }
    }
}
