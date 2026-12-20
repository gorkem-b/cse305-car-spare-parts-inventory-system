/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransactionAndAlertServiceTest.java - Unit tests for US-05, US-06, and US-07 service logic
 */
package com.adu.cse305.inventory.unit;

import com.adu.cse305.inventory.dto.LowStockAlertResponse;
import com.adu.cse305.inventory.dto.StockTransactionRequest;
import com.adu.cse305.inventory.dto.StockTransactionResponse;
import com.adu.cse305.inventory.entity.Category;
import com.adu.cse305.inventory.entity.Role;
import com.adu.cse305.inventory.entity.Shelf;
import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.entity.StockTransaction;
import com.adu.cse305.inventory.entity.TransactionType;
import com.adu.cse305.inventory.entity.WarehouseStaff;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.InsufficientStockException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.exception.ShelfCapacityOverflowException;
import com.adu.cse305.inventory.repository.SparePartRepository;
import com.adu.cse305.inventory.repository.StockTransactionRepository;
import com.adu.cse305.inventory.repository.WarehouseStaffRepository;
import com.adu.cse305.inventory.security.StaffPrincipal;
import com.adu.cse305.inventory.service.LowStockAlertService;
import com.adu.cse305.inventory.service.StockTransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Verifies US-05 atomic stock math & HTTP 400/409/422 guards, US-06 severity ranking,
 * and US-07 Clerk 'R (Own)' scoping & RFC 4180 CSV escaping.
 */
@ExtendWith(MockitoExtension.class)
class StockTransactionAndAlertServiceTest {

    @Mock
    private StockTransactionRepository stockTransactionRepository;
    @Mock
    private SparePartRepository sparePartRepository;
    @Mock
    private WarehouseStaffRepository warehouseStaffRepository;

    private StockTransactionService txService;
    private LowStockAlertService alertService;

    private WarehouseStaff manager;
    private WarehouseStaff clerk;
    private SparePart brakePad;

    @BeforeEach
    void setUp() {
        txService = new StockTransactionService(
                stockTransactionRepository, sparePartRepository, warehouseStaffRepository);
        alertService = new LowStockAlertService(sparePartRepository);

        Category cat = new Category("Braking", "Brake components");
        cat.setId(1L);
        Shelf shelf = new Shelf("A1-S01", "Aisle-01", 50);
        shelf.setId(2L);

        brakePad = new SparePart(
                "BRK-001", "Brake Pad, Ceramic", "Bosch",
                new BigDecimal("49.95"), 20, 10, cat, shelf);
        brakePad.setId(10L);

        manager = new WarehouseStaff("EMP-001", "System Manager", Role.WAREHOUSE_MANAGER, "hash");
        manager.setId(1L);

        clerk = new WarehouseStaff("EMP-101", "Clerk One", Role.WAREHOUSE_CLERK, "hash");
        clerk.setId(2L);
    }

    @Test
    void transactionTypeParsesCaseInsensitivelyAndRejectsInvalidValues() {
        assertEquals(TransactionType.INBOUND, TransactionType.fromValue("inbound"));
        assertEquals(TransactionType.OUTBOUND, TransactionType.fromValue(" OUTBOUND "));
        assertThrows(IllegalArgumentException.class, () -> TransactionType.fromValue(" "));
        assertThrows(IllegalArgumentException.class, () -> TransactionType.fromValue("TRANSFER"));
    }

    @Test
    void inboundAndOutboundUpdateStockAndEnforceOverflowNegativeDuplicateAndPositiveQty() {
        when(warehouseStaffRepository.findByEmployeeNumberIgnoreCase("EMP-001")).thenReturn(Optional.of(manager));
        when(sparePartRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(brakePad));
        when(sparePartRepository.sumStockQuantityByShelfId(2L)).thenReturn(20L);
        when(stockTransactionRepository.save(any(StockTransaction.class))).thenAnswer(inv -> {
            StockTransaction tx = inv.getArgument(0);
            tx.setId(99L);
            return tx;
        });

        // INBOUND 15 fits (remaining capacity = 50 - 20 = 30) -> stockQuantity becomes 35
        StockTransactionResponse inRes = txService.recordTransaction(
                new StockTransactionRequest(null, null, TransactionType.INBOUND, 15, 10L), "EMP-001");
        assertEquals(35, inRes.currentPartStockQuantity());
        assertTrue(inRes.transactionNumber().startsWith("TX-"));

        // INBOUND 40 overflows shelf (remaining capacity = 50 - 20 = 30 in mock) -> 422
        assertThrows(ShelfCapacityOverflowException.class, () -> txService.recordTransaction(
                new StockTransactionRequest("TX-OVERFLOW", null, TransactionType.INBOUND, 40, 10L), "EMP-001"));

        // OUTBOUND 25 succeeds -> stockQuantity becomes 10
        StockTransactionResponse outRes = txService.recordTransaction(
                new StockTransactionRequest("TX-OUT-1", null, TransactionType.OUTBOUND, 25, 10L), "EMP-001");
        assertEquals(10, outRes.currentPartStockQuantity());

        // OUTBOUND 15 exceeds current stock (10) -> InsufficientStockException (422)
        assertThrows(InsufficientStockException.class, () -> txService.recordTransaction(
                new StockTransactionRequest("TX-NEG-1", null, TransactionType.OUTBOUND, 15, 10L), "EMP-001"));

        // Non-positive quantity -> BadRequestException (400)
        assertThrows(BadRequestException.class, () -> txService.recordTransaction(
                new StockTransactionRequest("TX-ZERO", null, TransactionType.INBOUND, 0, 10L), "EMP-001"));

        // Duplicate transactionNumber -> DuplicateResourceException (409)
        when(stockTransactionRepository.existsByTransactionNumberIgnoreCase("TX-DUP")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> txService.recordTransaction(
                new StockTransactionRequest("TX-DUP", null, TransactionType.INBOUND, 5, 10L), "EMP-001"));
    }

    @Test
    void auditSearchCsvExportAndClerkOwnScopingWorkAccurately() {
        StockTransaction managerTx = new StockTransaction(
                "TX-MGR-1", LocalDateTime.of(2026, 12, 18, 10, 30),
                TransactionType.INBOUND, 12, brakePad, manager);
        managerTx.setId(101L);

        StaffPrincipal managerPrincipal = StaffPrincipal.fromEntity(manager);
        StaffPrincipal clerkPrincipal = StaffPrincipal.fromEntity(clerk);

        // startDate > endDate -> BadRequestException (400)
        assertThrows(BadRequestException.class, () -> txService.searchTransactions(
                LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10),
                null, null, null, null, managerPrincipal));

        // Clerk attempting to view manager's transaction by ID -> AccessDeniedException (403)
        when(stockTransactionRepository.findWithDetailsById(101L)).thenReturn(Optional.of(managerTx));
        assertThrows(AccessDeniedException.class, () -> txService.getTransactionById(101L, clerkPrincipal));
        assertEquals("TX-MGR-1", txService.getTransactionById(101L, managerPrincipal).transactionNumber());

        // Missing ID -> ResourceNotFoundException (404)
        when(stockTransactionRepository.findWithDetailsById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> txService.getTransactionById(404L, managerPrincipal));

        // Clerk search delegates dynamic Specification with newest-first sorting
        when(stockTransactionRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of());
        assertTrue(txService.searchTransactions(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31),
                "BRK", "EMP-001", null, TransactionType.INBOUND, clerkPrincipal).isEmpty());

        // Manager CSV export quotes values containing commas ("Brake Pad, Ceramic")
        when(stockTransactionRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(managerTx));
        String csv = new String(txService.exportAuditCsv(
                null, null, null, null, null, null, managerPrincipal), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("transactionNumber,date,transactionType,quantity,partNumber,partName,employeeNumber,employeeFullName,employeeRole"));
        assertTrue(csv.contains("\"Brake Pad, Ceramic\""));
    }

    @Test
    void lowStockAlertServiceClassifiesSeverityProperly() {
        Category cat = brakePad.getCategory();
        Shelf shelf = brakePad.getShelf();

        SparePart zeroStock = new SparePart("OUT-1", "Belt", "Gates", BigDecimal.TEN, 0, 10, cat, shelf);
        zeroStock.setId(1L);
        SparePart criticalStock = new SparePart("CRT-1", "Filter", "Bosch", BigDecimal.TEN, 4, 10, cat, shelf);
        criticalStock.setId(2L);
        SparePart warningStock = new SparePart("LOW-1", "Plug", "NGK", BigDecimal.TEN, 8, 10, cat, shelf);
        warningStock.setId(3L);

        when(sparePartRepository.findLowStockParts()).thenReturn(List.of(zeroStock, criticalStock, warningStock));
        List<LowStockAlertResponse> alerts = alertService.getLowStockWatchlist();

        assertEquals(3, alerts.size());
        assertEquals("OUT_OF_STOCK", alerts.get(0).severity());
        assertEquals(10, alerts.get(0).shortageAmount());
        assertEquals("CRITICAL", alerts.get(1).severity());
        assertEquals(6, alerts.get(1).shortageAmount());
        assertEquals("LOW_STOCK", alerts.get(2).severity());
        assertEquals(2, alerts.get(2).shortageAmount());
    }
}
