/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: Shelf.java - JPA entity mapping the Shelf physical storage concept (US-03 / TSK-105)
 */
package com.adu.cse305.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Physical storage unit and aisle location inside the warehouse facility.
 * Identified by unique shelfCode, aisleNumber, and strictly positive integer capacity (> 0).
 */
@Entity
@Table(name = "shelf")
public class Shelf {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shelf_code", nullable = false, unique = true, length = 50)
    private String shelfCode;

    @Column(name = "aisle_number", nullable = false, length = 50)
    private String aisleNumber;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    /** Default JPA constructor. */
    public Shelf() {
    }

    public Shelf(String shelfCode, String aisleNumber, Integer capacity) {
        this.shelfCode = shelfCode;
        this.aisleNumber = aisleNumber;
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getShelfCode() {
        return shelfCode;
    }

    public void setShelfCode(String shelfCode) {
        this.shelfCode = shelfCode;
    }

    public String getAisleNumber() {
        return aisleNumber;
    }

    public void setAisleNumber(String aisleNumber) {
        this.aisleNumber = aisleNumber;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }
}
