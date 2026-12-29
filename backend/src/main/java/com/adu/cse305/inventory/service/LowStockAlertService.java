/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: LowStockAlertService.java - Real-time threshold watchlist sorted by shortage severity with suppliers (US-06, US-11)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.LowStockAlertResponse;
import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.repository.SparePartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Computes real-time low-stock alerts for SparePart items where stockQuantity <= minimumStockLevel,
 * sorted by shortage severity descending, and embeds linked Supplier contact details (US-06, US-11).
 */
@Service
public class LowStockAlertService {

    private static final Comparator<SparePart> SHORTAGE_SEVERITY_ORDER = Comparator
            .comparingInt((SparePart sp) -> sp.getMinimumStockLevel() - sp.getStockQuantity())
            .reversed()
            .thenComparingInt(SparePart::getStockQuantity)
            .thenComparing(sp -> sp.getPartNumber() == null ? "" : sp.getPartNumber(), String.CASE_INSENSITIVE_ORDER);

    private final SparePartRepository sparePartRepository;

    public LowStockAlertService(SparePartRepository sparePartRepository) {
        this.sparePartRepository = sparePartRepository;
    }

    @Transactional(readOnly = true)
    public List<LowStockAlertResponse> getLowStockWatchlist() {
        return sparePartRepository.findLowStockParts().stream()
                .sorted(SHORTAGE_SEVERITY_ORDER)
                .map(LowStockAlertResponse::fromEntity)
                .toList();
    }
}
