/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: CategoryRepository.java - Spring Data JPA repository for Category (TSK-103)
 */
package com.adu.cse305.inventory.repository;

import com.adu.cse305.inventory.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Persistence queries for Category CRUD and case-insensitive categoryName uniqueness checks.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** Checks case-insensitive duplicate categoryName prior to creation (US-02 BDD #2). */
    boolean existsByCategoryNameIgnoreCase(String categoryName);

    /** Checks case-insensitive duplicate categoryName excluding the category being updated. */
    boolean existsByCategoryNameIgnoreCaseAndIdNot(String categoryName, Long id);

    /** Returns all categories sorted alphabetically by categoryName for UI dropdowns. */
    List<Category> findAllByOrderByCategoryNameAsc();
}
