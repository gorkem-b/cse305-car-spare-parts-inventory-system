/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: LowStockAlertService.java - Real-time threshold watchlist query sorted by shortage severity (US-06 / TSK-203)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.LowStockAlertResponse;
import com.adu.cse305.inventory.repository.SparePartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Computes real-time low-stock alerts for SparePart items where stockQuantity <= minimumStockLevel.
 * Alerts automatically clear once INBOUND replenishment restores stockQuantity > minimumStockLevel.
 */
@Service
public class LowStockAlertService {

    private final SparePartRepository sparePartRepository;

    public LowStockAlertService(SparePartRepository sparePartRepository) {
        this.sparePartRepository = sparePartRepository;
    }

    @Transactional(readOnly = true)
    public List<LowStockAlertResponse> getLowStockWatchlist() {
        return sparePartRepository.findLowStockParts().stream()
                .map(LowStockAlertResponse::fromEntity)
                .toList();
    }
}
