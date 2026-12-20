/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: CatalogAndStorageIntegrationTest.java - Integration tests for Category 409, Shelf 400, and SparePart 422 (TSK-104, TSK-106, TSK-108b)
 */
package com.adu.cse305.inventory.integration;

import com.adu.cse305.inventory.dto.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifies US-02, US-03, and US-04 BDD acceptance criteria end-to-end:
 * - US-02: Category CRUD & case-insensitive duplicate categoryName -> HTTP 409
 * - US-03: Shelf aisleNumber filter & capacity <= 0 or duplicate shelfCode -> HTTP 400
 * - US-04: 1:1..* Category/Shelf links, search bar query, duplicate partNumber -> HTTP 409,
 *          and shelf capacity overflow -> HTTP 422 Unprocessable Entity
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogAndStorageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String managerBearer;

    @BeforeEach
    void authenticateManager() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("EMP-001", "Manager@123"))))
                .andExpect(status().isOk())
                .andReturn();
        String jwt = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("token").asText();
        managerBearer = "Bearer " + jwt;
    }

    @Test
    void us02CategoryCrudAndCaseInsensitiveDuplicateReturnsHttp409() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequest("Braking System", "Brake rotors, pads, and calipers"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryName").value("Braking System"))
                .andReturn();
        long catId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Case-insensitive duplicate on create -> HTTP 409 Conflict
        mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequest("braking system", "Lowercase duplicate attempt"))))
                .andExpect(status().isConflict());

        // Create second category and verify case-insensitive duplicate on update -> HTTP 409
        MvcResult second = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequest("Cooling System", "Radiators and water pumps"))))
                .andExpect(status().isCreated())
                .andReturn();
        long secondId = objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/categories/" + secondId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequest("BRAKING SYSTEM", "Uppercase collision"))))
                .andExpect(status().isConflict());

        // Valid update, get by ID, and delete unreferenced category
        mockMvc.perform(put("/api/categories/" + secondId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequest("Thermal & Cooling", "Radiators, thermostats, hoses"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryName").value("Thermal & Cooling"));

        mockMvc.perform(get("/api/categories/" + catId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryName").value("Braking System"));

        mockMvc.perform(delete("/api/categories/" + secondId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/categories/999999")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isNotFound());
    }

    @Test
    void us03ShelfAisleFilterAndValidationReturnsHttp400OnNonPositiveCapacityOrDuplicateCode() throws Exception {
        mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("A1-S01", "Aisle-01", 100))))
                .andExpect(status().isCreated());

        MvcResult shelfA2 = mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("A2-S01", "Aisle-02", 80))))
                .andExpect(status().isCreated())
                .andReturn();
        long shelfA2Id = objectMapper.readTree(shelfA2.getResponse().getContentAsString()).get("id").asLong();

        // Filter by aisleNumber returns only matching aisle shelves (US-03 BDD #1)
        mockMvc.perform(get("/api/shelves")
                        .param("aisleNumber", "Aisle-01")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].shelfCode").value("A1-S01"));

        // capacity <= 0 -> HTTP 400 Bad Request (US-03 BDD #2)
        mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("A1-ZERO", "Aisle-01", 0))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("A1-NEG", "Aisle-01", -10))))
                .andExpect(status().isBadRequest());

        // Duplicate shelfCode -> HTTP 400 Bad Request (US-03 BDD #2)
        mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("a1-s01", "Aisle-09", 50))))
                .andExpect(status().isBadRequest());

        // Duplicate shelfCode on update -> HTTP 400 Bad Request
        mockMvc.perform(put("/api/shelves/" + shelfA2Id)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("A1-S01", "Aisle-02", 90))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/shelves/" + shelfA2Id)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shelfCode").value("A2-S01"));

        mockMvc.perform(delete("/api/shelves/" + shelfA2Id)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isNoContent());
    }

    @Test
    void us04SparePartOneToManyAssociationsCatalogSearchAndHttp422ShelfCapacityOverflow() throws Exception {
        // Setup 1 Category and 1 Shelf (capacity = 100) to host 1..* SpareParts
        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequest("Engine Filtration", "Oil, air, and cabin filters"))))
                .andExpect(status().isCreated())
                .andReturn();
        long catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult shelfRes = mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("B1-S01", "Aisle-B1", 100))))
                .andExpect(status().isCreated())
                .andReturn();
        long shelfId = objectMapper.readTree(shelfRes.getResponse().getContentAsString()).get("id").asLong();

        // Register SparePart #1 with stockQuantity = 65 (remaining capacity = 35)
        MvcResult part1Res = mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SparePartRequest(
                                "FLT-OIL-001", "Spin-On Oil Filter", "Mann-Filter",
                                new BigDecimal("14.50"), 65, 15, catId, shelfId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryName").value("Engine Filtration"))
                .andExpect(jsonPath("$.shelfCode").value("B1-S01"))
                .andReturn();
        long part1Id = objectMapper.readTree(part1Res.getResponse().getContentAsString()).get("id").asLong();

        // Attempt SparePart #2 with stockQuantity = 40 (> remaining capacity 35) -> HTTP 422 Unprocessable Entity
        mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SparePartRequest(
                                "FLT-AIR-002", "Panel Air Filter", "Bosch",
                                new BigDecimal("22.00"), 40, 10, catId, shelfId))))
                .andExpect(status().isUnprocessableEntity());

        // Register SparePart #2 with stockQuantity = 35 (exact remaining capacity) -> HTTP 201 Created (verifies 1:1..*)
        mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SparePartRequest(
                                "FLT-AIR-002", "Panel Air Filter", "Bosch",
                                new BigDecimal("22.00"), 35, 10, catId, shelfId))))
                .andExpect(status().isCreated());

        // Duplicate partNumber -> HTTP 409 Conflict
        mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SparePartRequest(
                                "flt-oil-001", "Duplicate Oil Filter", "Mann-Filter",
                                new BigDecimal("14.50"), 1, 1, catId, shelfId))))
                .andExpect(status().isConflict());

        // Verify live search by brand, partNumber, and categoryId
        mockMvc.perform(get("/api/spare-parts")
                        .param("q", "bosch")
                        .param("categoryId", String.valueOf(catId))
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].partNumber").value("FLT-AIR-002"));

        mockMvc.perform(get("/api/spare-parts/" + part1Id)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.partNumber").value("FLT-OIL-001"));

        // Verify FK deletion protection: Category and Shelf referenced by SpareParts cannot be deleted (HTTP 409)
        mockMvc.perform(delete("/api/categories/" + catId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/shelves/" + shelfId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isConflict());

        // Verify OpenAPI 3 specification & Swagger UI availability (Extended DoD Gate #4)
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").exists());

        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void validationEdgeCasesMalformedJsonBlankFiltersAndTokenEdgeBranchesReturnExpectedStatuses() throws Exception {
        // Malformed JSON / unsupported Role enum -> HTTP 400 Bad Request
        mockMvc.perform(post("/api/staff")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeNumber\":\"EMP-777\",\"fullName\":\"Bad Role\",\"role\":\"INVALID_ROLE\",\"password\":\"Pass@123\"}"))
                .andExpect(status().isBadRequest());

        // Jakarta Bean Validation field error -> HTTP 400 Bad Request
        mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryName\":\"   \",\"description\":\"Blank name\"}"))
                .andExpect(status().isBadRequest());

        // Blank aisleNumber and blank search query fall back to unfiltered listing -> HTTP 200 OK
        mockMvc.perform(get("/api/shelves")
                        .param("aisleNumber", "   ")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/spare-parts")
                        .param("q", "   ")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk());

        // Invalid Bearer token header -> HTTP 401 Unauthorized
        mockMvc.perform(get("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Basic dXNlcjpwYXNz"))
                .andExpect(status().isUnauthorized());
    }
}
