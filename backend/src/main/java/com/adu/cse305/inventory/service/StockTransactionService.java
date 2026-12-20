/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransactionService.java - Atomic INBOUND/OUTBOUND movements, row locking, audit filtering & CSV export (US-05, US-07)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.StockTransactionRequest;
import com.adu.cse305.inventory.dto.StockTransactionResponse;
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
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Implements atomic, append-only StockTransaction recording under pessimistic row-level locking
 * (PESSIMISTIC_WRITE), negative-stock prevention (HTTP 422), shelf capacity checks on INBOUND (HTTP 422),
 * RBAC-scoped chronological audit queries (US-07), and RFC 4180 CSV report export.
 */
@Service
public class StockTransactionService {

    private static final DateTimeFormatter TX_NUM_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter CSV_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final StockTransactionRepository stockTransactionRepository;
    private final SparePartRepository sparePartRepository;
    private final WarehouseStaffRepository warehouseStaffRepository;

    public StockTransactionService(
            StockTransactionRepository stockTransactionRepository,
            SparePartRepository sparePartRepository,
            WarehouseStaffRepository warehouseStaffRepository) {
        this.stockTransactionRepository = stockTransactionRepository;
        this.sparePartRepository = sparePartRepository;
        this.warehouseStaffRepository = warehouseStaffRepository;
    }

    /**
     * Records an append-only INBOUND or OUTBOUND transaction and atomically updates SparePart.stockQuantity
     * while holding a pessimistic row-level lock on the target SparePart (US-05 / TSK-201b).
     */
    @Transactional
    public StockTransactionResponse recordTransaction(
            StockTransactionRequest request,
            String authenticatedEmployeeNumber) {

        if (request.quantity() == null || request.quantity() <= 0) {
            throw new BadRequestException("Transaction quantity must be a positive integer greater than 0.");
        }

        String transactionNumber = resolveTransactionNumber(request.transactionNumber());
        if (stockTransactionRepository.existsByTransactionNumberIgnoreCase(transactionNumber)) {
            throw new DuplicateResourceException(
                    "StockTransaction already exists with transactionNumber: " + transactionNumber);
        }

        WarehouseStaff staff = warehouseStaffRepository.findByEmployeeNumberIgnoreCase(authenticatedEmployeeNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Authenticated WarehouseStaff not found: " + authenticatedEmployeeNumber));

        // Pessimistic write lock serializes concurrent stock updates on the same SparePart row (RSK-01 mitigation)
        SparePart part = sparePartRepository.findByIdForUpdate(request.sparePartId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "SparePart not found with id: " + request.sparePartId()));

        int currentQty = part.getStockQuantity();
        int movementQty = request.quantity();

        if (request.transactionType() == TransactionType.INBOUND) {
            Shelf shelf = part.getShelf();
            long usedUnits = sparePartRepository.sumStockQuantityByShelfId(shelf.getId());
            long remainingCapacity = shelf.getCapacity() - usedUnits;
            if (movementQty > remainingCapacity) {
                throw new ShelfCapacityOverflowException(
                        "Shelf capacity overflow on '" + shelf.getShelfCode() + "': remaining capacity is "
                                + remainingCapacity + " units (capacity " + shelf.getCapacity()
                                + ", occupied " + usedUnits + "), which is less than INBOUND quantity of "
                                + movementQty + ".");
            }
            part.setStockQuantity(currentQty + movementQty);
        } else {
            if (currentQty < movementQty) {
                throw new InsufficientStockException(
                        "Insufficient stock for SparePart '" + part.getPartNumber() + "': available stockQuantity is "
                                + currentQty + " units, cannot deduct OUTBOUND quantity of " + movementQty + ".");
            }
            part.setStockQuantity(currentQty - movementQty);
        }

        sparePartRepository.save(part);

        LocalDateTime txDate = request.date() != null ? request.date() : LocalDateTime.now();
        StockTransaction saved = stockTransactionRepository.save(new StockTransaction(
                transactionNumber,
                txDate,
                request.transactionType(),
                movementQty,
                part,
                staff
        ));
        return StockTransactionResponse.fromEntity(saved);
    }

    /**
     * Queries chronological StockTransaction history (descending order) applying optional filters
     * and enforcing Assignment #2 Warehouse Clerk 'R (Own)' scoping (US-07 / TSK-205).
     */
    @Transactional(readOnly = true)
    public List<StockTransactionResponse> searchTransactions(
            LocalDate startDate,
            LocalDate endDate,
            String partNumber,
            String employeeNumber,
            Long sparePartId,
            TransactionType transactionType,
            StaffPrincipal principal) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must not be after endDate.");
        }

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.atTime(LocalTime.MAX) : null;

        String partPattern = toLikePattern(partNumber);
        final String employeeExact = (principal.getRole() == Role.WAREHOUSE_CLERK)
                // Assignment #2 RBAC Matrix: Warehouse Clerk has R (Own) on StockTransaction
                ? principal.getEmployeeNumber().toLowerCase(Locale.ROOT)
                : null;
        final String employeePattern = (principal.getRole() == Role.WAREHOUSE_CLERK)
                ? null
                : toLikePattern(employeeNumber);

        Specification<StockTransaction> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (startDateTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), startDateTime));
            }
            if (endDateTime != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), endDateTime));
            }
            if (sparePartId != null) {
                predicates.add(cb.equal(root.get("sparePart").get("id"), sparePartId));
            }
            if (transactionType != null) {
                predicates.add(cb.equal(root.get("transactionType"), transactionType));
            }
            if (partPattern != null) {
                predicates.add(cb.like(cb.lower(root.get("sparePart").get("partNumber")), partPattern));
            }
            if (employeeExact != null) {
                predicates.add(cb.equal(cb.lower(root.get("warehouseStaff").get("employeeNumber")), employeeExact));
            }
            if (employeePattern != null) {
                predicates.add(cb.like(cb.lower(root.get("warehouseStaff").get("employeeNumber")), employeePattern));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort newestFirst = Sort.by(Sort.Order.desc("date"), Sort.Order.desc("id"));
        return stockTransactionRepository.findAll(spec, newestFirst)
                .stream()
                .map(StockTransactionResponse::fromEntity)
                .toList();
    }

    /**
     * Retrieves a single StockTransaction by ID while enforcing 'R (Own)' ownership for Warehouse Clerks.
     */
    @Transactional(readOnly = true)
    public StockTransactionResponse getTransactionById(Long id, StaffPrincipal principal) {
        StockTransaction tx = stockTransactionRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StockTransaction not found with id: " + id));

        if (principal.getRole() == Role.WAREHOUSE_CLERK
                && !tx.getWarehouseStaff().getEmployeeNumber().equalsIgnoreCase(principal.getEmployeeNumber())) {
            throw new AccessDeniedException("Warehouse Clerk may only view their own StockTransaction records.");
        }

        return StockTransactionResponse.fromEntity(tx);
    }

    /**
     * Generates a read-only RFC 4180 CSV audit report matching the active audit filters (US-07 BDD #2).
     */
    @Transactional(readOnly = true)
    public byte[] exportAuditCsv(
            LocalDate startDate,
            LocalDate endDate,
            String partNumber,
            String employeeNumber,
            Long sparePartId,
            TransactionType transactionType,
            StaffPrincipal principal) {

        List<StockTransactionResponse> rows = searchTransactions(
                startDate, endDate, partNumber, employeeNumber, sparePartId, transactionType, principal);

        StringBuilder csv = new StringBuilder();
        csv.append("transactionNumber,date,transactionType,quantity,partNumber,partName,employeeNumber,employeeFullName,employeeRole\n");

        for (StockTransactionResponse row : rows) {
            csv.append(escapeCsv(row.transactionNumber())).append(',')
                    .append(escapeCsv(row.date().format(CSV_DATE_FORMAT))).append(',')
                    .append(escapeCsv(row.transactionType().name())).append(',')
                    .append(row.quantity()).append(',')
                    .append(escapeCsv(row.partNumber())).append(',')
                    .append(escapeCsv(row.partName())).append(',')
                    .append(escapeCsv(row.employeeNumber())).append(',')
                    .append(escapeCsv(row.employeeFullName())).append(',')
                    .append(escapeCsv(row.employeeRole().name()))
                    .append('\n');
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String resolveTransactionNumber(String provided) {
        if (provided != null && !provided.isBlank()) {
            return provided.trim();
        }
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        return "TX-" + LocalDateTime.now().format(TX_NUM_TIMESTAMP) + "-" + suffix;
    }

    private String toLikePattern(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return "%" + raw.trim().toLowerCase(Locale.ROOT) + "%";
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuoting = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuoting) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
