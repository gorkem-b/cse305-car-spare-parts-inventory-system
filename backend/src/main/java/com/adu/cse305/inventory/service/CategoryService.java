/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: CategoryService.java - Business logic for Category CRUD and case-insensitive uniqueness (US-02 / TSK-103)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.CategoryRequest;
import com.adu.cse305.inventory.dto.CategoryResponse;
import com.adu.cse305.inventory.entity.Category;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.repository.CategoryRepository;
import com.adu.cse305.inventory.repository.SparePartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages automotive spare part functional groups and enforces case-insensitive categoryName uniqueness (HTTP 409).
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final SparePartRepository sparePartRepository;

    public CategoryService(CategoryRepository categoryRepository, SparePartRepository sparePartRepository) {
        this.categoryRepository = categoryRepository;
        this.sparePartRepository = sparePartRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAllCategories() {
        return categoryRepository.findAllByOrderByCategoryNameAsc().stream()
                .map(CategoryResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        return CategoryResponse.fromEntity(category);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String trimmedName = request.categoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCase(trimmedName)) {
            throw new DuplicateResourceException(
                    "Category already exists with categoryName (case-insensitive): " + trimmedName);
        }

        String trimmedDesc = request.description() != null ? request.description().trim() : null;
        Category saved = categoryRepository.save(new Category(trimmedName, trimmedDesc));
        return CategoryResponse.fromEntity(saved);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        String trimmedName = request.categoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new DuplicateResourceException(
                    "Another Category already exists with categoryName (case-insensitive): " + trimmedName);
        }

        existing.setCategoryName(trimmedName);
        existing.setDescription(request.description() != null ? request.description().trim() : null);
        return CategoryResponse.fromEntity(categoryRepository.save(existing));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (sparePartRepository.existsByCategoryId(id)) {
            throw new DuplicateResourceException(
                    "Cannot delete Category '" + existing.getCategoryName() + "' because SparePart records reference it.");
        }
        categoryRepository.delete(existing);
    }
}
