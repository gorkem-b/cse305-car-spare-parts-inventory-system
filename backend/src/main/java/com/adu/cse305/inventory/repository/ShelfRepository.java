/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: ShelfRepository.java - Spring Data JPA repository for Shelf with aisleNumber filtering (TSK-105)
 */
package com.adu.cse305.inventory.repository;

import com.adu.cse305.inventory.entity.Shelf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Persistence queries for physical Shelf units, shelfCode uniqueness, and aisleNumber filtering.
 */
@Repository
public interface ShelfRepository extends JpaRepository<Shelf, Long> {

    /** Checks whether a shelfCode already exists (case-insensitive) on creation (US-03 BDD #2). */
    boolean existsByShelfCodeIgnoreCase(String shelfCode);

    /** Checks whether another shelf already uses the given shelfCode on update. */
    boolean existsByShelfCodeIgnoreCaseAndIdNot(String shelfCode, Long id);

    /** Filters shelves by designated aisleNumber (case-insensitive) ordered by shelfCode (US-03 BDD #1). */
    List<Shelf> findByAisleNumberIgnoreCaseOrderByShelfCodeAsc(String aisleNumber);

    /** Lists all shelves ordered by aisleNumber and shelfCode. */
    List<Shelf> findAllByOrderByAisleNumberAscShelfCodeAsc();
}
