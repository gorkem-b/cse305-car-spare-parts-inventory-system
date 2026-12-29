/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SparePart.java - JPA entity mapping SparePart with Category, Shelf, VehicleModel (M:N), and Supplier (M:N)
 */
package com.adu.cse305.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Physical automotive replacement component stored and tracked in the warehouse.
 * Enforces mandatory 1:1..* associations to Category (Includes) and Shelf (Stores),
 * plus M:N associations to VehicleModel (Is-compatible-with) and Supplier (Supplies).
 */
@Entity
@Table(name = "spare_part")
public class SparePart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "part_number", nullable = false, unique = true, length = 80)
    private String partNumber;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "brand", nullable = false, length = 100)
    private String brand;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;

    @Column(name = "minimum_stock_level", nullable = false)
    private Integer minimumStockLevel;

    /** Mandatory association: Category (1) -- Includes -- (1..*) SparePart. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    /** Mandatory association: Shelf (1) -- Stores -- (1..*) SparePart. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shelf_id", nullable = false)
    private Shelf shelf;

    /** M:N association (US-09): SparePart (1..*) -- Is-compatible-with -- (1..*) VehicleModel. */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "spare_part_vehicle_model",
            joinColumns = @JoinColumn(name = "spare_part_id"),
            inverseJoinColumns = @JoinColumn(name = "vehicle_model_id")
    )
    private Set<VehicleModel> compatibleVehicles = new LinkedHashSet<>();

    /** M:N association (US-11): Supplier (1..*) -- Supplies -- (1..*) SparePart. */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "supplier_spare_part",
            joinColumns = @JoinColumn(name = "spare_part_id"),
            inverseJoinColumns = @JoinColumn(name = "supplier_id")
    )
    private Set<Supplier> suppliers = new LinkedHashSet<>();

    /** Default JPA constructor. */
    public SparePart() {
    }

    public SparePart(
            String partNumber,
            String name,
            String brand,
            BigDecimal unitPrice,
            Integer stockQuantity,
            Integer minimumStockLevel,
            Category category,
            Shelf shelf) {
        this.partNumber = partNumber;
        this.name = name;
        this.brand = brand;
        this.unitPrice = unitPrice;
        this.stockQuantity = stockQuantity;
        this.minimumStockLevel = minimumStockLevel;
        this.category = category;
        this.shelf = shelf;
    }

    public boolean addCompatibleVehicle(VehicleModel vehicle) {
        boolean added = this.compatibleVehicles.add(vehicle);
        if (added) {
            vehicle.getCompatibleParts().add(this);
        }
        return added;
    }

    public boolean removeCompatibleVehicle(VehicleModel vehicle) {
        boolean removed = this.compatibleVehicles.remove(vehicle);
        if (removed) {
            vehicle.getCompatibleParts().remove(this);
        }
        return removed;
    }

    public boolean addSupplier(Supplier supplier) {
        boolean added = this.suppliers.add(supplier);
        if (added) {
            supplier.getSuppliedParts().add(this);
        }
        return added;
    }

    public boolean removeSupplier(Supplier supplier) {
        boolean removed = this.suppliers.remove(supplier);
        if (removed) {
            supplier.getSuppliedParts().remove(this);
        }
        return removed;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPartNumber() {
        return partNumber;
    }

    public void setPartNumber(String partNumber) {
        this.partNumber = partNumber;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public Integer getMinimumStockLevel() {
        return minimumStockLevel;
    }

    public void setMinimumStockLevel(Integer minimumStockLevel) {
        this.minimumStockLevel = minimumStockLevel;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Shelf getShelf() {
        return shelf;
    }

    public void setShelf(Shelf shelf) {
        this.shelf = shelf;
    }

    public Set<VehicleModel> getCompatibleVehicles() {
        return compatibleVehicles;
    }

    public Set<Supplier> getSuppliers() {
        return suppliers;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SparePart other)) {
            return false;
        }
        String keyA = partNumber == null ? "" : partNumber.trim().toLowerCase(Locale.ROOT);
        String keyB = other.partNumber == null ? "" : other.partNumber.trim().toLowerCase(Locale.ROOT);
        return Objects.equals(keyA, keyB);
    }

    @Override
    public int hashCode() {
        return Objects.hash(partNumber == null ? "" : partNumber.trim().toLowerCase(Locale.ROOT));
    }
}
