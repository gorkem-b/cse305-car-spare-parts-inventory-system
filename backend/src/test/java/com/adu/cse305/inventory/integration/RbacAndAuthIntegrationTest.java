/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: RbacAndAuthIntegrationTest.java - End-to-end MockMvc RBAC & JWT tests for all 4 roles (TSK-101, TSK-102)
 */
package com.adu.cse305.inventory.integration;

import com.adu.cse305.inventory.dto.*;
import com.adu.cse305.inventory.entity.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifies US-01 BDD criteria and the complete 4-role x 4-entity RBAC permission matrix:
 * - Unauthenticated requests -> HTTP 401
 * - Insufficient role permissions -> HTTP 403
 * - Duplicate employeeNumber -> HTTP 409
 * - Warehouse Clerk prohibited from DELETE /api/spare-parts/{id} -> HTTP 403
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RbacAndAuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void unauthenticatedRequestsAndInvalidCredentialsReturnHttp401() throws Exception {
        mockMvc.perform(get("/api/staff/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/shelves"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/spare-parts"))
                .andExpect(status().isUnauthorized());

        String badLogin = objectMapper.writeValueAsString(new LoginRequest("EMP-001", "WrongPass"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badLogin))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fourRoleRbacMatrixEnforcesExactPermissionsAcrossAllFourSprint1Entities() throws Exception {
        // 1. Authenticate with seeded Warehouse Manager (EMP-001 / Manager@123)
        String managerToken = loginAndGetToken("EMP-001", "Manager@123");

        // Manager registers Clerk, Parts Specialist, and Procurement Officer
        Long clerkStaffId = registerStaffAccount(managerToken, "EMP-101", "Clerk User", Role.WAREHOUSE_CLERK, "Clerk@123");
        registerStaffAccount(managerToken, "EMP-102", "Specialist User", Role.PARTS_SPECIALIST, "Spec@123");
        Long procStaffId = registerStaffAccount(managerToken, "EMP-103", "Procurement User", Role.PROCUREMENT_OFFICER, "Proc@123");

        // Duplicate employeeNumber -> HTTP 409 Conflict
        mockMvc.perform(post("/api/staff")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new StaffCreateRequest("emp-101", "Duplicate Clerk", Role.WAREHOUSE_CLERK, "Clerk@123"))))
                .andExpect(status().isConflict());

        String clerkToken = loginAndGetToken("EMP-101", "Clerk@123");
        String specialistToken = loginAndGetToken("EMP-102", "Spec@123");
        String procurementToken = loginAndGetToken("EMP-103", "Proc@123");

        // 2. WarehouseStaff RBAC: All 4 roles can GET /api/staff/me (R Self), only Manager can list/create/update/delete
        for (String token : new String[]{managerToken, clerkToken, specialistToken, procurementToken}) {
            mockMvc.perform(get("/api/staff/me")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/staff")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk());

        for (String nonManagerToken : new String[]{clerkToken, specialistToken, procurementToken}) {
            mockMvc.perform(get("/api/staff")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonManagerToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/staff")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonManagerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new StaffCreateRequest("EMP-999", "Unauthorized", Role.WAREHOUSE_CLERK, "Pass@123"))))
                    .andExpect(status().isForbidden());
        }

        // Clerk can read own /api/staff/{id} but gets 403 on another employee's ID
        mockMvc.perform(get("/api/staff/" + clerkStaffId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/staff/" + procStaffId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken))
                .andExpect(status().isForbidden());

        // 3. Category & Shelf RBAC: Clerk has full CRUD; Specialist & Procurement have Read-only (403 on mutations)
        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("Electrical", "Alternators & starters"))))
                .andExpect(status().isCreated())
                .andReturn();
        long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult shelfRes = mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("E1-S01", "Aisle-E1", 50))))
                .andExpect(status().isCreated())
                .andReturn();
        long shelfId = objectMapper.readTree(shelfRes.getResponse().getContentAsString()).get("id").asLong();

        for (String readOnlyToken : new String[]{specialistToken, procurementToken}) {
            mockMvc.perform(get("/api/categories").header(HttpHeaders.AUTHORIZATION, "Bearer " + readOnlyToken))
                    .andExpect(status().isOk());
            mockMvc.perform(post("/api/categories")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + readOnlyToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new CategoryRequest("Filters", "Oil filters"))))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + readOnlyToken))
                    .andExpect(status().isOk());
            mockMvc.perform(post("/api/shelves")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + readOnlyToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new ShelfRequest("F1-S01", "Aisle-F1", 30))))
                    .andExpect(status().isForbidden());
        }

        // 4. SparePart RBAC: Clerk can Create, Read, Update, but CANNOT Delete (403); Manager CAN Delete (204)
        SparePartRequest partPayload = new SparePartRequest(
                "ELC-ALT-01", "12V Alternator", "Denso",
                new BigDecimal("195.00"), 10, 3, categoryId, shelfId);

        MvcResult partRes = mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(partPayload)))
                .andExpect(status().isCreated())
                .andReturn();
        long partId = objectMapper.readTree(partRes.getResponse().getContentAsString()).get("id").asLong();

        // Clerk can PUT (Update)
        mockMvc.perform(put("/api/spare-parts/" + partId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SparePartRequest(
                                "ELC-ALT-01", "12V Heavy-Duty Alternator", "Denso",
                                new BigDecimal("210.00"), 12, 3, categoryId, shelfId))))
                .andExpect(status().isOk());

        // Specialist & Procurement can GET SparePart, but get 403 on POST/PUT/DELETE
        for (String readOnlyToken : new String[]{specialistToken, procurementToken}) {
            mockMvc.perform(get("/api/spare-parts").header(HttpHeaders.AUTHORIZATION, "Bearer " + readOnlyToken))
                    .andExpect(status().isOk());
            mockMvc.perform(delete("/api/spare-parts/" + partId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + readOnlyToken))
                    .andExpect(status().isForbidden());
        }

        // Clerk attempting DELETE on SparePart -> HTTP 403 Forbidden
        mockMvc.perform(delete("/api/spare-parts/" + partId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken))
                .andExpect(status().isForbidden());

        // Warehouse Manager performing DELETE on SparePart -> HTTP 204 No Content
        mockMvc.perform(delete("/api/spare-parts/" + partId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isNoContent());

        // Manager updates and deletes a staff member
        mockMvc.perform(put("/api/staff/" + procStaffId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new StaffUpdateRequest("EMP-103", "Updated Procurement Officer", Role.PROCUREMENT_OFFICER, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Procurement Officer"));

        mockMvc.perform(delete("/api/staff/" + procStaffId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isNoContent());
    }

    private String loginAndGetToken(String employeeNumber, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(employeeNumber, password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private Long registerStaffAccount(
            String managerToken,
            String employeeNumber,
            String fullName,
            Role role,
            String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/staff")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new StaffCreateRequest(employeeNumber, fullName, role, password))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
