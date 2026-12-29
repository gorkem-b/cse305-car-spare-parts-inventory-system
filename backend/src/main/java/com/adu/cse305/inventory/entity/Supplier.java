/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: Supplier.java - JPA entity mapping Supplier vendor directory concept (US-10 / TSK-303a)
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

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * External vendor supplying replacement parts to the warehouse.
 * Conceptual attributes from Assignment #1: companyName, phoneNumber, email, address.
 */
@Entity
@Table(name = "supplier")
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_name", nullable = false, length = 150)
    private String companyName;

    @Column(name = "phone_number", nullable = false, length = 40)
    private String phoneNumber;

    @Column(name = "email", nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "address", nullable = false, length = 300)
    private String address;

    /** M:N association: Supplier (1..*) -- Supplies -- (1..*) SparePart. */
    @ManyToMany(mappedBy = "suppliers", fetch = FetchType.LAZY)
    private Set<SparePart> suppliedParts = new LinkedHashSet<>();

    /** Default JPA constructor. */
    public Supplier() {
    }

    public Supplier(String companyName, String phoneNumber, String email, String address) {
        this.companyName = companyName;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Set<SparePart> getSuppliedParts() {
        return suppliedParts;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Supplier other)) {
            return false;
        }
        String keyA = companyName == null ? "" : companyName.trim().toLowerCase(Locale.ROOT);
        String keyB = other.companyName == null ? "" : other.companyName.trim().toLowerCase(Locale.ROOT);
        return Objects.equals(keyA, keyB);
    }

    @Override
    public int hashCode() {
        return Objects.hash(companyName == null ? "" : companyName.trim().toLowerCase(Locale.ROOT));
    }
}
