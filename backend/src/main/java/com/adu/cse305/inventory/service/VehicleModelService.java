/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: VehicleModelService.java - Normalized VehicleModel CRUD and M:N SparePart fitment matrix service (US-08, US-09)
 */
package com.adu.cse305.inventory.service;

import com.adu.cse305.inventory.dto.SparePartResponse;
import com.adu.cse305.inventory.dto.VehicleModelRequest;
import com.adu.cse305.inventory.dto.VehicleModelResponse;
import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.entity.VehicleModel;
import com.adu.cse305.inventory.exception.BadRequestException;
import com.adu.cse305.inventory.exception.DuplicateResourceException;
import com.adu.cse305.inventory.exception.ResourceNotFoundException;
import com.adu.cse305.inventory.repository.SparePartRepository;
import com.adu.cse305.inventory.repository.VehicleModelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Enforces US-08 normalized (make, modelName, productionYear) composite uniqueness (HTTP 409)
 * and US-09 M:N SparePart--VehicleModel fitment matrix without duplicate pairs.
 */
@Service
public class VehicleModelService {

    public static final int MIN_PRODUCTION_YEAR = 1950;
    public static final int MAX_PRODUCTION_YEAR = 2100;

    private final VehicleModelRepository vehicleModelRepository;
    private final SparePartRepository sparePartRepository;

    public VehicleModelService(
            VehicleModelRepository vehicleModelRepository,
            SparePartRepository sparePartRepository) {
        this.vehicleModelRepository = vehicleModelRepository;
        this.sparePartRepository = sparePartRepository;
    }

    @Transactional(readOnly = true)
    public List<VehicleModelResponse> listVehicleModels(String query) {
        List<VehicleModel> models = (query != null && !query.isBlank())
                ? vehicleModelRepository.searchByKeyword("%" + VehicleModel.normalizeKey(query) + "%")
                : vehicleModelRepository.findAllByOrderByMakeAscModelNameAscProductionYearDesc();
        return models.stream()
                .map(vm -> VehicleModelResponse.fromEntity(
                        vm,
                        vehicleModelRepository.countCompatiblePartsByVehicleModelId(vm.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleModelResponse getVehicleModelById(Long id) {
        VehicleModel model = findOrThrow(id);
        long count = vehicleModelRepository.countCompatiblePartsByVehicleModelId(id);
        return VehicleModelResponse.fromEntity(model, count);
    }

    @Transactional
    public VehicleModelResponse createVehicleModel(VehicleModelRequest request) {
        validateVehicleFields(request);

        String normMake = VehicleModel.normalizeKey(request.make());
        String normModel = VehicleModel.normalizeKey(request.modelName());
        if (vehicleModelRepository.existsByNormalizedMakeAndNormalizedModelNameAndProductionYear(
                normMake, normModel, request.productionYear())) {
            throw new DuplicateResourceException(
                    "VehicleModel already exists for normalized composite key: "
                            + VehicleModel.cleanWhitespace(request.make()) + " / "
                            + VehicleModel.cleanWhitespace(request.modelName()) + " / "
                            + request.productionYear());
        }

        VehicleModel created = new VehicleModel(request.make(), request.modelName(), request.productionYear());
        VehicleModel saved = vehicleModelRepository.save(created);
        return VehicleModelResponse.fromEntity(saved, 0L);
    }

    @Transactional
    public VehicleModelResponse updateVehicleModel(Long id, VehicleModelRequest request) {
        validateVehicleFields(request);
        VehicleModel existing = findOrThrow(id);

        String normMake = VehicleModel.normalizeKey(request.make());
        String normModel = VehicleModel.normalizeKey(request.modelName());
        if (vehicleModelRepository.existsByNormalizedMakeAndNormalizedModelNameAndProductionYearAndIdNot(
                normMake, normModel, request.productionYear(), id)) {
            throw new DuplicateResourceException(
                    "Another VehicleModel already uses normalized composite key: "
                            + VehicleModel.cleanWhitespace(request.make()) + " / "
                            + VehicleModel.cleanWhitespace(request.modelName()) + " / "
                            + request.productionYear());
        }

        existing.setMake(request.make());
        existing.setModelName(request.modelName());
        existing.setProductionYear(request.productionYear());
        VehicleModel saved = vehicleModelRepository.save(existing);
        long count = vehicleModelRepository.countCompatiblePartsByVehicleModelId(id);
        return VehicleModelResponse.fromEntity(saved, count);
    }

    @Transactional
    public void deleteVehicleModel(Long id) {
        VehicleModel existing = findOrThrow(id);
        List<SparePart> linkedParts = sparePartRepository.findCompatiblePartsByVehicleModelId(id);
        for (SparePart part : linkedParts) {
            SparePart hydrated = sparePartRepository.findWithVehiclesById(part.getId()).orElse(part);
            hydrated.removeCompatibleVehicle(existing);
        }
        vehicleModelRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public List<SparePartResponse> listCompatiblePartsForVehicle(Long vehicleModelId) {
        findOrThrow(vehicleModelId);
        return sparePartRepository.findCompatiblePartsByVehicleModelId(vehicleModelId).stream()
                .map(SparePartResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VehicleModelResponse> listCompatibleVehiclesForPart(Long sparePartId) {
        if (!sparePartRepository.existsById(sparePartId)) {
            throw new ResourceNotFoundException("SparePart not found with id: " + sparePartId);
        }
        return vehicleModelRepository.findCompatibleVehiclesBySparePartId(sparePartId).stream()
                .map(vm -> VehicleModelResponse.fromEntity(
                        vm,
                        vehicleModelRepository.countCompatiblePartsByVehicleModelId(vm.getId())))
                .toList();
    }

    @Transactional
    public VehicleModelResponse linkSparePartToVehicle(Long sparePartId, Long vehicleModelId) {
        SparePart part = sparePartRepository.findWithVehiclesById(sparePartId)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + sparePartId));
        VehicleModel vehicle = findOrThrow(vehicleModelId);

        if (!part.addCompatibleVehicle(vehicle)) {
            throw new DuplicateResourceException(
                    "Compatibility fitment pair already exists between SparePart '"
                            + part.getPartNumber() + "' and VehicleModel '"
                            + vehicle.getMake() + " " + vehicle.getModelName()
                            + " (" + vehicle.getProductionYear() + ")'.");
        }

        sparePartRepository.save(part);
        long count = vehicleModelRepository.countCompatiblePartsByVehicleModelId(vehicleModelId);
        return VehicleModelResponse.fromEntity(vehicle, count);
    }

    @Transactional
    public void unlinkSparePartFromVehicle(Long sparePartId, Long vehicleModelId) {
        SparePart part = sparePartRepository.findWithVehiclesById(sparePartId)
                .orElseThrow(() -> new ResourceNotFoundException("SparePart not found with id: " + sparePartId));
        VehicleModel vehicle = findOrThrow(vehicleModelId);

        if (!part.removeCompatibleVehicle(vehicle)) {
            throw new ResourceNotFoundException(
                    "Compatibility fitment link does not exist between SparePart '"
                            + part.getPartNumber() + "' and VehicleModel ID " + vehicleModelId + ".");
        }
        sparePartRepository.save(part);
    }

    private VehicleModel findOrThrow(Long id) {
        return vehicleModelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VehicleModel not found with id: " + id));
    }

    private void validateVehicleFields(VehicleModelRequest request) {
        if (request == null
                || VehicleModel.cleanWhitespace(request.make()).isEmpty()
                || VehicleModel.cleanWhitespace(request.modelName()).isEmpty()) {
            throw new BadRequestException("Vehicle make and modelName must not be blank.");
        }
        if (request.productionYear() == null
                || request.productionYear() < MIN_PRODUCTION_YEAR
                || request.productionYear() > MAX_PRODUCTION_YEAR) {
            throw new BadRequestException(
                    "Vehicle productionYear must be between " + MIN_PRODUCTION_YEAR + " and " + MAX_PRODUCTION_YEAR + ".");
        }
    }
}
