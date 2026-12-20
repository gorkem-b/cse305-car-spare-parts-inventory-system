/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: CategoryController.java - RBAC-guarded Category CRUD endpoints (US-02 / TSK-103)
 */
package com.adu.cse305.inventory.controller;

import com.adu.cse305.inventory.dto.CategoryRequest;
import com.adu.cse305.inventory.dto.CategoryResponse;
import com.adu.cse305.inventory.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Exposes /api/categories enforcing Assignment #2 RBAC permissions:
 * - Read: all 4 roles
 * - Create, Update, Delete: WAREHOUSE_MANAGER and WAREHOUSE_CLERK
 */
@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "US-02 Functional spare part Category CRUD with case-insensitive uniqueness")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "List all spare part categories ordered alphabetically")
    public ResponseEntity<List<CategoryResponse>> listCategories() {
        return ResponseEntity.ok(categoryService.listAllCategories());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK','PARTS_SPECIALIST','PROCUREMENT_OFFICER')")
    @Operation(summary = "Retrieve a single Category by ID")
    public ResponseEntity<CategoryResponse> findCategory(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.getCategoryById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Create a new Category (HTTP 409 on case-insensitive duplicate categoryName)")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.createCategory(payload));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Update an existing Category (HTTP 409 on case-insensitive duplicate categoryName)")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest payload) {
        return ResponseEntity.ok(categoryService.updateCategory(id, payload));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_CLERK')")
    @Operation(summary = "Delete a Category if no SparePart records reference it")
    public ResponseEntity<Void> removeCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }
}
