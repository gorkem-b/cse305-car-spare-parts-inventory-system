/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SupplierService.java - Supplier directory CRUD validation and M:N SparePart vendor sourcing (US-10, US-11)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.dto.SupplierRequest;
import com.adu.cse305.inventory.dto.SupplierResponse;
import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.entity.Supplier;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.repository.SparePartRepository;
import com.adu.cse305.inventory.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Enforces US-10 RFC email & normalized phone validation, uniqueness constraints (HTTP 409),
 * and US-11 M:N Supplier--SparePart sourcing associations.
 */
@Service
public class SupplierService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_ALLOWED_CHARS =
            Pattern.compile("^\\+?[0-9][0-9\\s()\\-]{6,24}$");

    private final SupplierRepository supplierRepository;
    private final SparePartRepository sparePartRepository;

    public SupplierService(
            SupplierRepository supplierRepository,
            SparePartRepository sparePartRepository) {
        this.supplierRepository = supplierRepository;
        this.sparePartRepository = sparePartRepository;
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> listSuppliers(String query) {
        List<Supplier> suppliers = (query != null && !query.isBlank())
                ? supplierRepository.searchByKeyword("%" + query.trim().toLowerCase(Locale.ROOT) + "%")
                : supplierRepository.findAllByOrderByCompanyNameAsc();
        return suppliers.stream()
                .map(s -> SupplierResponse.fromEntity(
                        s,
                        supplierRepository.countSuppliedPartsBySupplierId(s.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public SupplierResponse getSupplierById(Long id) {
        Supplier supplier = findOrThrow(id);
        long count = supplierRepository.countSuppliedPartsBySupplierId(id);
        return SupplierResponse.fromEntity(supplier, count);
    }

    @Transactional
    public SupplierResponse createSupplier(SupplierRequest request) {
        String companyName = normalizeText(request == null ? null : request.companyName(), "companyName");
        String phone = validateAndNormalizePhone(request == null ? null : request.phoneNumber());
        String email = validateAndNormalizeEmail(request == null ? null : request.email());
        String address = normalizeText(request == null ? null : request.address(), "address");

        if (supplierRepository.existsByCompanyNameIgnoreCase(companyName)) {
            throw new DuplicateResourceException("Supplier already exists with companyName: " + companyName);
        }
        if (supplierRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Supplier already exists with email: " + email);
        }

        Supplier created = new Supplier(companyName, phone, email, address);
        Supplier saved = supplierRepository.save(created);
        return SupplierResponse.fromEntity(saved, 0L);
    }

    @Transactional
    public SupplierResponse updateSupplier(Long id, SupplierRequest request) {
        Supplier existing = findOrThrow(id);
        String companyName = normalizeText(request == null ? null : request.companyName(), "companyName");
        String phone = validateAndNormalizePhone(request == null ? null : request.phoneNumber());
        String email = validateAndNormalizeEmail(request == null ? null : request.email());
        String address = normalizeText(request == null ? null : request.address(), "address");

        if (supplierRepository.existsByCompanyNameIgnoreCaseAndIdNot(companyName, id)) {
            throw new DuplicateResourceException("Another Supplier already uses companyName: " + companyName);
        }
        if (supplierRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateResourceException("Another Supplier already uses email: " + email);
        }

        existing.setCompanyName(companyName);
        existing.setPhoneNumber(phone);
        existing.setEmail(email);
        existing.setAddress(address);
        Supplier saved = supplierRepository.save(existing);
        long count = supplierRepository.countSuppliedPartsBySupplierId(id);
        return SupplierResponse.fromEntity(saved, count);
    }

    @Transactional
    public void deleteSupplier(Long id) {
        Supplier existing = findOrThrow(id);
        List<SparePart> suppliedParts = sparePartRepository.findPartsBySupplierId(id);
        for (SparePart part : suppliedParts) {
            SparePart hydrated = sparePartRepository.findWithSuppliersById(part.getId()).orElse(part);
            hydrated.removeSupplier(existing);
        }
        supplierRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> listSuppliersForSparePart(Long sparePartId) {
        if (!sparePartRepository.existsById(sparePartId)) {
            throw new ResourceNotFoundException("SparePart not found with id: " + sparePartId);
        }
        return supplierRepository.findSuppliersBySparePartId(sparePartId).stream()
                .map(s -> SupplierResponse.fromEntity(
                        s,
                        supplierRepository.countSuppliedPartsBySupplierId(s.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SparePartResponse> listSparePartsForSupplier(Long supplierId) {
        findOrThrow(supplierId);
        return sparePartRepository.findPartsBySupplierId(supplierId).stream()
                .map(SparePartResponse::fromEntity)
                .toList();
    }

    @Transactional
    public SupplierResponse linkSupplierToSparePart(Long sparePartId, Long supplierId) {
        SparePart part = sparePartRepository.findWithSuppliersById(sparePartId)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + sparePartId));
        Supplier supplier = findOrThrow(supplierId);

        if (!part.addSupplier(supplier)) {
            throw new DuplicateResourceException(
                    "Supplier '" + supplier.getCompanyName()
                            + "' is already linked to SparePart '" + part.getPartNumber() + "'.");
        }
        sparePartRepository.save(part);
        long count = supplierRepository.countSuppliedPartsBySupplierId(supplierId);
        return SupplierResponse.fromEntity(supplier, count);
    }

    @Transactional
    public void unlinkSupplierFromSparePart(Long sparePartId, Long supplierId) {
        SparePart part = sparePartRepository.findWithSuppliersById(sparePartId)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + sparePartId));
        Supplier supplier = findOrThrow(supplierId);

        if (!part.removeSupplier(supplier)) {
            throw new ResourceNotFoundException(
                    "Supplier link does not exist between SparePart '"
                            + part.getPartNumber() + "' and Supplier ID " + supplierId + ".");
        }
        sparePartRepository.save(part);
    }

    private Supplier findOrThrow(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
    }

    private String normalizeText(String raw, String fieldName) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BadRequestException("Supplier " + fieldName + " must not be blank.");
        }
        return raw.trim().replaceAll("\\s+", " ");
    }

    private String validateAndNormalizeEmail(String rawEmail) {
        if (rawEmail == null || rawEmail.trim().isEmpty()) {
            throw new BadRequestException("Supplier email is required.");
        }
        String normalized = rawEmail.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new BadRequestException("Supplier email must be a valid RFC-formatted email address: " + rawEmail);
        }
        return normalized;
    }

    private String validateAndNormalizePhone(String rawPhone) {
        if (rawPhone == null || rawPhone.trim().isEmpty()) {
            throw new BadRequestException("Supplier phoneNumber is required.");
        }
        String normalized = rawPhone.trim().replaceAll("\\s+", " ");
        long digitCount = normalized.chars().filter(Character::isDigit).count();
        if (!PHONE_ALLOWED_CHARS.matcher(normalized).matches() || digitCount < 7 || digitCount > 20) {
            throw new BadRequestException("Supplier phoneNumber format is invalid: " + rawPhone);
        }
        return normalized;
    }
}
