/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransactionController.java - RBAC-guarded append-only StockTransaction & CSV audit API (US-05, US-07)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.StockTransactionRequest;
import com.adu.cse305.inventory.dto.StockTransactionResponse;
import com.adu.cse305.inventory.entity.TransactionType;
import com.adu.cse305.inventory.security.StaffPrincipal;
import com.adu.cse305.inventory.service.StockTransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Exposes append-only /api/stock-transactions enforcing Assignment #2 RBAC Matrix:
 * - POST (Record INBOUND/OUTBOUND): WAREHOUSE_MANAGER, WAREHOUSE_CLERK
 * - GET (List / Filter / Detail): All 4 roles (WAREHOUSE_CLERK automatically scoped to own records)
 * - GET /export (Audit CSV): WAREHOUSE_MANAGER only
 * Note: PUT/DELETE endpoints are intentionally omitted to preserve strict audit immutability.
 */
@RestController
@RequestMapping("/api/stock-transactions")
@Tag(name = "StockTransactions", description = "US-05 & US-07 Atomic INBOUND/OUTBOUND stock movements, chronological audit log, and CSV export")
public class StockTransactionController {

    private final StockTransactionService stockTransactionService;

    public StockTransactionController(StockTransactionService stockTransactionService) {
        this.stockTransactionService = stockTransactionService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Record an atomic INBOUND or OUTBOUND StockTransaction (HTTP 422 on negative stock or shelf overflow)")
    public ResponseEntity<StockTransactionResponse> recordTransaction(
            @Valid @RequestBody StockTransactionRequest payload,
            @AuthenticationPrincipal StaffPrincipal principal) {
        StockTransactionResponse created = stockTransactionService.recordTransaction(
                payload, principal.getEmployeeNumber());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Filter chronological StockTransaction audit history (descending order; Clerk sees own records only)")
    public ResponseEntity<List<StockTransactionResponse>> listAuditHistory(
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "partNumber", required = false) String partNumber,
            @RequestParam(name = "employeeNumber", required = false) String employeeNumber,
            @RequestParam(name = "sparePartId", required = false) Long sparePartId,
            @RequestParam(name = "transactionType", required = false) TransactionType transactionType,
            @AuthenticationPrincipal StaffPrincipal principal) {
        return ResponseEntity.ok(stockTransactionService.searchTransactions(
                startDate, endDate, partNumber, employeeNumber, sparePartId, transactionType, principal));
    }

    @GetMapping("/export")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @Operation(summary = "Export filtered StockTransaction audit history as read-only CSV (Warehouse Manager only)")
    public ResponseEntity<byte[]> exportAuditCsv(
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "partNumber", required = false) String partNumber,
            @RequestParam(name = "employeeNumber", required = false) String employeeNumber,
            @RequestParam(name = "sparePartId", required = false) Long sparePartId,
            @RequestParam(name = "transactionType", required = false) TransactionType transactionType,
            @AuthenticationPrincipal StaffPrincipal principal) {

        byte[] csvBytes = stockTransactionService.exportAuditCsv(
                startDate, endDate, partNumber, employeeNumber, sparePartId, transactionType, principal);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"stock_transactions_audit.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Retrieve a single immutable StockTransaction by ID (Clerk restricted to own records)")
    public ResponseEntity<StockTransactionResponse> getTransactionById(
            @PathVariable Long id,
            @AuthenticationPrincipal StaffPrincipal principal) {
        return ResponseEntity.ok(stockTransactionService.getTransactionById(id, principal));
    }
}
