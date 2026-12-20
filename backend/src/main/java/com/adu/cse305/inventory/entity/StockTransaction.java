/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransaction.java - Append-only JPA entity mapping StockTransaction (US-05 / TSK-201a)
 */
package com.adu.cse305.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Represents an immutable, append-only inbound or outbound warehouse stock movement.
 * Preserves exact Assignment #1 conceptual attributes:
 * transactionNumber, date, transactionType, quantity,
 * plus mandatory associations to SparePart (1) and WarehouseStaff (1).
 */
@Entity
@Table(name = "stock_transaction")
public class StockTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_number", nullable = false, unique = true, length = 60)
    private String transactionNumber;

    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime date;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    /** Mandatory association: StockTransaction (1..*) -- Updates -- (1) SparePart. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "spare_part_id", nullable = false)
    private SparePart sparePart;

    /** Mandatory association: WarehouseStaff (1) -- Records -- (1..*) StockTransaction. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_staff_id", nullable = false)
    private WarehouseStaff warehouseStaff;

    /** Default JPA constructor. */
    public StockTransaction() {
    }

    public StockTransaction(
            String transactionNumber,
            LocalDateTime date,
            TransactionType transactionType,
            Integer quantity,
            SparePart sparePart,
            WarehouseStaff warehouseStaff) {
        this.transactionNumber = transactionNumber;
        this.date = date;
        this.transactionType = transactionType;
        this.quantity = quantity;
        this.sparePart = sparePart;
        this.warehouseStaff = warehouseStaff;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTransactionNumber() {
        return transactionNumber;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public SparePart getSparePart() {
        return sparePart;
    }

    public WarehouseStaff getWarehouseStaff() {
        return warehouseStaff;
    }
}
