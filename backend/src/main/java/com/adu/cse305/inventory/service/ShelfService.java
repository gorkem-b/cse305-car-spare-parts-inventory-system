/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfService.java - Shelf CRUD, aisle filtering, HTTP 400 guards, and US-12 occupancy utilization metrics
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.ShelfRequest;
import com.adu.cse305.inventory.dto.ShelfResponse;
import com.adu.cse305.inventory.entity.Shelf;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.exception.ShelfCapacityOverflowException;
import com.adu.cse305.inventory.repository.ShelfRepository;
import com.adu.cse305.inventory.repository.SparePartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Configures physical warehouse Shelf locations, filters by aisleNumber, rejects
 * capacity <= 0 or duplicate shelfCode submissions with HTTP 400 (US-03), and computes
 * live occupancy percentage (SUM(stockQuantity) / capacity * 100) for US-12.
 */
@Service
public class ShelfService {

    private final ShelfRepository shelfRepository;
    private final SparePartRepository sparePartRepository;

    public ShelfService(ShelfRepository shelfRepository, SparePartRepository sparePartRepository) {
        this.shelfRepository = shelfRepository;
        this.sparePartRepository = sparePartRepository;
    }

    @Transactional(readOnly = true)
    public List<ShelfResponse> listShelves(String aisleNumber) {
        List<Shelf> shelves = (aisleNumber != null && !aisleNumber.isBlank())
                ? shelfRepository.findByAisleNumberIgnoreCaseOrderByShelfCodeAsc(aisleNumber.trim())
                : shelfRepository.findAllByOrderByAisleNumberAscShelfCodeAsc();

        Map<Long, long[]> statsByShelfId = new HashMap<>();
        for (Object[] row : sparePartRepository.summarizeOccupancyByShelf()) {
            if (row != null && row.length >= 3 && row[0] instanceof Number shelfIdNum) {
                long occupied = row[1] instanceof Number n1 ? n1.longValue() : 0L;
                long partCount = row[2] instanceof Number n2 ? n2.longValue() : 0L;
                statsByShelfId.put(shelfIdNum.longValue(), new long[]{occupied, partCount});
            }
        }

        return shelves.stream()
                .map(shelf -> {
                    long[] stats = statsByShelfId.getOrDefault(shelf.getId(), new long[]{0L, 0L});
                    return ShelfResponse.fromEntity(shelf, stats[0], stats[1]);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public ShelfResponse getShelfById(Long id) {
        Shelf shelf = shelfRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found with id: " + id));
        long occupied = sparePartRepository.sumStockQuantityByShelfId(id);
        long partCount = sparePartRepository.countByShelfId(id);
        return ShelfResponse.fromEntity(shelf, occupied, partCount);
    }

    @Transactional
    public ShelfResponse createShelf(ShelfRequest request) {
        if (request.capacity() == null || request.capacity() <= 0) {
            throw new BadRequestException("Shelf capacity must be a positive integer greater than 0.");
        }

        String trimmedCode = request.shelfCode().trim();
        if (shelfRepository.existsByShelfCodeIgnoreCase(trimmedCode)) {
            throw new BadRequestException("Duplicate shelfCode is not allowed: " + trimmedCode);
        }

        Shelf created = new Shelf(trimmedCode, request.aisleNumber().trim(), request.capacity());
        return ShelfResponse.fromEntity(shelfRepository.save(created), 0L, 0L);
    }

    @Transactional
    public ShelfResponse updateShelf(Long id, ShelfRequest request) {
        if (request.capacity() == null || request.capacity() <= 0) {
            throw new BadRequestException("Shelf capacity must be a positive integer greater than 0.");
        }

        Shelf existing = shelfRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found with id: " + id));

        String trimmedCode = request.shelfCode().trim();
        if (shelfRepository.existsByShelfCodeIgnoreCaseAndIdNot(trimmedCode, id)) {
            throw new BadRequestException("Duplicate shelfCode is not allowed: " + trimmedCode);
        }

        long currentlyStoredUnits = sparePartRepository.sumStockQuantityByShelfId(id);
        if (request.capacity() < currentlyStoredUnits) {
            throw new ShelfCapacityOverflowException(
                    "Cannot reduce Shelf '" + trimmedCode + "' capacity to " + request.capacity()
                            + " because " + currentlyStoredUnits + " units are currently stored on it.");
        }

        existing.setShelfCode(trimmedCode);
        existing.setAisleNumber(request.aisleNumber().trim());
        existing.setCapacity(request.capacity());
        long partCount = sparePartRepository.countByShelfId(id);
        return ShelfResponse.fromEntity(shelfRepository.save(existing), currentlyStoredUnits, partCount);
    }

    @Transactional
    public void deleteShelf(Long id) {
        Shelf existing = shelfRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found with id: " + id));

        if (sparePartRepository.existsByShelfId(id)) {
            throw new DuplicateResourceException(
                    "Cannot delete Shelf '" + existing.getShelfCode() + "' because SparePart records are stored on it.");
        }
        shelfRepository.delete(existing);
    }
}
