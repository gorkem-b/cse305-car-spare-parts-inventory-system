/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfService.java - Business logic for Shelf configuration, aisle filtering, and HTTP 400 validation (US-03)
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

import java.util.List;

/**
 * Configures physical warehouse Shelf locations, filters by aisleNumber, and rejects
 * capacity <= 0 or duplicate shelfCode submissions with HTTP 400 Bad Request (US-03 BDD #2).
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
        return shelves.stream().map(ShelfResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public ShelfResponse getShelfById(Long id) {
        Shelf shelf = shelfRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found with id: " + id));
        return ShelfResponse.fromEntity(shelf);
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
        return ShelfResponse.fromEntity(shelfRepository.save(created));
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
        return ShelfResponse.fromEntity(shelfRepository.save(existing));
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
