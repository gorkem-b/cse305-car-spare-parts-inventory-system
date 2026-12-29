/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SparePartService.java - Master SparePart CRUD, search, HTTP 422 shelf capacity guards, and US-12 relocation
 */
package com.adu.cse305.inventory.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Implements SparePart master catalog CRUD, keyword/category search without nullable SQL parameters,
 * mandatory 1:1..* links to Category and Shelf, and capacity-guarded shelf relocation (US-04, US-12).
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
        boolean hasQuery = query != null && !query.isBlank();
        String pattern = hasQuery ? "%" + query.trim().toLowerCase(Locale.ROOT) + "%" : null;

        List<SparePart> results;
        if (hasQuery && categoryId != null) {
            results = sparePartRepository.searchByKeywordAndCategoryOrdered(pattern, categoryId);
        } else if (hasQuery) {
            results = sparePartRepository.searchByKeywordOrdered(pattern);
        } else if (categoryId != null) {
            results = sparePartRepository.findByCategoryIdOrdered(categoryId);
        } else {
            results = sparePartRepository.findAllCatalogOrdered();
        }
        return results.stream().map(SparePartResponse::fromEntity).toList();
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

    /**
     * Relocates a SparePart to a new target Shelf under pessimistic row-level locking (US-12 / TSK-305).
     * Rejects and rolls back with HTTP 422 if target shelf free capacity < part.stockQuantity.
     */
    @Transactional
    public PartRelocationResponse relocateSparePart(Long sparePartId, PartRelocationRequest request) {
        if (request == null || request.targetShelfId() == null) {
            throw new BadRequestException("targetShelfId is required for part relocation.");
        }

        SparePart part = sparePartRepository.findByIdForUpdate(sparePartId)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + sparePartId));

        Shelf sourceShelf = part.getShelf();
        if (sourceShelf.getId().equals(request.targetShelfId())) {
            throw new BadRequestException(
                    "SparePart '" + part.getPartNumber() + "' is already located on Shelf '"
                            + sourceShelf.getShelfCode() + "'.");
        }

        Shelf targetShelf = resolveShelf(request.targetShelfId());
        long targetUsedUnits = sparePartRepository.sumStockQuantityByShelfId(targetShelf.getId());
        int partQty = part.getStockQuantity();
        enforceRemainingShelfCapacity(targetShelf, targetUsedUnits, partQty);

        part.setShelf(targetShelf);
        sparePartRepository.save(part);

        long newTargetOccupied = targetUsedUnits + partQty;
        double newOccupancyPct = Math.round((newTargetOccupied * 10000.0) / targetShelf.getCapacity()) / 100.0;

        return new PartRelocationResponse(
                part.getId(),
                part.getPartNumber(),
                part.getName(),
                partQty,
                sourceShelf.getId(),
                sourceShelf.getShelfCode(),
                targetShelf.getId(),
                targetShelf.getShelfCode(),
                newOccupancyPct
        );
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
