/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: VehicleModel.java - JPA entity mapping VehicleModel with normalized composite uniqueness (US-08 / TSK-301a)
 */
package com.adu.cse305.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Specific automobile model for which spare part compatibility is defined.
 * Conceptual attributes from Assignment #1: make, modelName, productionYear.
 */
@Entity
@Table(
        name = "vehicle_model",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_vehicle_model_composite",
                        columnNames = {"normalized_make", "normalized_model_name", "production_year"}
                )
        }
)
public class VehicleModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "make", nullable = false, length = 100)
    private String make;

    @Column(name = "model_name", nullable = false, length = 120)
    private String modelName;

    @Column(name = "production_year", nullable = false)
    private Integer productionYear;

    @Column(name = "normalized_make", nullable = false, length = 100)
    private String normalizedMake;

    @Column(name = "normalized_model_name", nullable = false, length = 120)
    private String normalizedModelName;

    /** M:N association: SparePart (1..*) -- Is-compatible-with -- (1..*) VehicleModel. */
    @ManyToMany(mappedBy = "compatibleVehicles", fetch = FetchType.LAZY)
    private Set<SparePart> compatibleParts = new LinkedHashSet<>();

    /** Default JPA constructor. */
    public VehicleModel() {
    }

    public VehicleModel(String make, String modelName, Integer productionYear) {
        setMake(make);
        setModelName(modelName);
        this.productionYear = productionYear;
    }

    /** Collapses leading/trailing and repeated internal whitespace to a single space. */
    public static String cleanWhitespace(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ");
    }

    /** Produces lowercase normalized key for case-folded composite uniqueness (US-08 BDD #2). */
    public static String normalizeKey(String value) {
        return cleanWhitespace(value).toLowerCase(Locale.ROOT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMake() {
        return make;
    }

    public final void setMake(String make) {
        this.make = cleanWhitespace(make);
        this.normalizedMake = normalizeKey(make);
    }

    public String getModelName() {
        return modelName;
    }

    public final void setModelName(String modelName) {
        this.modelName = cleanWhitespace(modelName);
        this.normalizedModelName = normalizeKey(modelName);
    }

    public Integer getProductionYear() {
        return productionYear;
    }

    public void setProductionYear(Integer productionYear) {
        this.productionYear = productionYear;
    }

    public String getNormalizedMake() {
        return normalizedMake;
    }

    public String getNormalizedModelName() {
        return normalizedModelName;
    }

    public Set<SparePart> getCompatibleParts() {
        return compatibleParts;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof VehicleModel other)) {
            return false;
        }
        return Objects.equals(normalizedMake, other.normalizedMake)
                && Objects.equals(normalizedModelName, other.normalizedModelName)
                && Objects.equals(productionYear, other.productionYear);
    }

    @Override
    public int hashCode() {
        return Objects.hash(normalizedMake, normalizedModelName, productionYear);
    }
}
