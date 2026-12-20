/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: Sprint2StockOpsIntegrationTest.java - End-to-end MockMvc tests for US-05, US-06, US-07 & RBAC
 */
package com.adu.cse305.inventory.integration;

import com.adu.cse305.inventory.dto.CategoryRequest;
import com.adu.cse305.inventory.dto.LoginRequest;
import com.adu.cse305.inventory.dto.ShelfRequest;
import com.adu.cse305.inventory.dto.SparePartRequest;
import com.adu.cse305.inventory.dto.StaffCreateRequest;
import com.adu.cse305.inventory.dto.StockTransactionRequest;
import com.adu.cse305.inventory.entity.Role;
import com.adu.cse305.inventory.entity.TransactionType;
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
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies US-05 atomic stock updates & negative-stock guards (HTTP 422),
 * US-06 real-time Low-Stock Watchlist trigger & auto-clear,
 * US-07 chronological descending audit history, filtering & CSV export,
 * and complete 4-role RBAC rules for Sprint #2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Sprint2StockOpsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String managerBearer;
    private String clerkBearer;
    private String specialistBearer;
    private String procurementBearer;
    private Long clerkId;
    private Long sparePartId;

    @BeforeEach
    void seedRolesAndPart() throws Exception {
        managerBearer = "Bearer " + login("EMP-001", "Manager@123");

        clerkId = createStaff("EMP-201", "Clerk Sprint2", Role.WAREHOUSE_CLERK, "Clerk@123");
        createStaff("EMP-202", "Specialist Sprint2", Role.PARTS_SPECIALIST, "Spec@123");
        createStaff("EMP-203", "Procurement Sprint2", Role.PROCUREMENT_OFFICER, "Proc@123");

        clerkBearer = "Bearer " + login("EMP-201", "Clerk@123");
        specialistBearer = "Bearer " + login("EMP-202", "Spec@123");
        procurementBearer = "Bearer " + login("EMP-203", "Proc@123");

        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("Ignition", "Spark plugs & coils"))))
                .andExpect(status().isCreated())
                .andReturn();
        long catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult shelfRes = mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("S2-A01", "Aisle-S2", 40))))
                .andExpect(status().isCreated())
                .andReturn();
        long shelfId = objectMapper.readTree(shelfRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult partRes = mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SparePartRequest(
                                "IGN-PLG-01", "Iridium Spark Plug", "NGK",
                                new BigDecimal("18.50"), 15, 10, catId, shelfId))))
                .andExpect(status().isCreated())
                .andReturn();
        sparePartId = objectMapper.readTree(partRes.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void us05AndUs06AtomicMovementsLowStockWatchlistTriggerAndAutoClearWorkEndToEnd() throws Exception {
        // Initially stockQuantity (15) > minimumStockLevel (10) -> Watchlist is empty
        mockMvc.perform(get("/api/low-stock-alerts")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Clerk records OUTBOUND of 8 -> stockQuantity drops to 7 (<= 10 -> alert triggers!)
        mockMvc.perform(post("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, clerkBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StockTransactionRequest(
                                "TX-S2-OUT1", LocalDateTime.of(2026, 12, 19, 9, 0),
                                TransactionType.OUTBOUND, 8, sparePartId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentPartStockQuantity").value(7))
                .andExpect(jsonPath("$.employeeNumber").value("EMP-201"));

        // Watchlist visible to BOTH Manager and Procurement Officer with shortageAmount = 3
        for (String bearer : new String[]{managerBearer, procurementBearer}) {
            mockMvc.perform(get("/api/low-stock-alerts")
                            .header(HttpHeaders.AUTHORIZATION, bearer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].partNumber").value("IGN-PLG-01"))
                    .andExpect(jsonPath("$[0].stockQuantity").value(7))
                    .andExpect(jsonPath("$[0].shortageAmount").value(3))
                    .andExpect(jsonPath("$[0].severity").value("LOW_STOCK"));
        }

        // Negative stock attempt: OUTBOUND 10 when only 7 remain -> HTTP 422
        mockMvc.perform(post("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, clerkBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StockTransactionRequest(
                                "TX-S2-NEG", null, TransactionType.OUTBOUND, 10, sparePartId))))
                .andExpect(status().isUnprocessableEntity());

        // Subsequent INBOUND of 10 restores stockQuantity to 17 (> 10 -> alert auto-clears!)
        mockMvc.perform(post("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StockTransactionRequest(
                                "TX-S2-IN1", LocalDateTime.of(2026, 12, 19, 14, 30),
                                TransactionType.INBOUND, 10, sparePartId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentPartStockQuantity").value(17));

        mockMvc.perform(get("/api/low-stock-alerts")
                        .header(HttpHeaders.AUTHORIZATION, procurementBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Shelf overflow on INBOUND: shelf capacity 40, stock 17 -> remaining 23; adding 30 returns HTTP 422
        mockMvc.perform(post("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StockTransactionRequest(
                                "TX-S2-OVF", null, TransactionType.INBOUND, 30, sparePartId))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void us07AuditLogOrderingFilteringCsvExportAndSprint2RbacMatrix() throws Exception {
        // Manager records older INBOUND transaction
        MvcResult mgrTx = mockMvc.perform(post("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StockTransactionRequest(
                                "TX-AUD-01", LocalDateTime.of(2026, 12, 10, 8, 15),
                                TransactionType.INBOUND, 5, sparePartId))))
                .andExpect(status().isCreated())
                .andReturn();
        long mgrTxId = objectMapper.readTree(mgrTx.getResponse().getContentAsString()).get("id").asLong();

        // Clerk records newer OUTBOUND transaction
        mockMvc.perform(post("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, clerkBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StockTransactionRequest(
                                "TX-AUD-02", LocalDateTime.of(2026, 12, 15, 16, 45),
                                TransactionType.OUTBOUND, 2, sparePartId))))
                .andExpect(status().isCreated());

        // Manager sees both in descending chronological order
        mockMvc.perform(get("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].transactionNumber").value("TX-AUD-02"))
                .andExpect(jsonPath("$[1].transactionNumber").value("TX-AUD-01"));

        // Clerk sees ONLY their own transaction (R Own) and gets 403 on Manager's transaction detail
        mockMvc.perform(get("/api/stock-transactions")
                        .header(HttpHeaders.AUTHORIZATION, clerkBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].transactionNumber").value("TX-AUD-02"));

        mockMvc.perform(get("/api/stock-transactions/" + mgrTxId)
                        .header(HttpHeaders.AUTHORIZATION, clerkBearer))
                .andExpect(status().isForbidden());

        // Date range + employeeNumber filter + CSV export by Manager
        MvcResult csvRes = mockMvc.perform(get("/api/stock-transactions/export")
                        .param("startDate", "2026-12-12")
                        .param("endDate", "2026-12-20")
                        .param("partNumber", "IGN-PLG")
                        .param("employeeNumber", "EMP-201")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("stock_transactions_audit.csv")))
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();

        String csvBody = csvRes.getResponse().getContentAsString();
        assertTrue(csvBody.contains("TX-AUD-02"));
        assertTrue(!csvBody.contains("TX-AUD-01"));

        // RBAC restrictions: Clerk, Specialist & Procurement cannot export CSV (403)
        for (String nonMgr : new String[]{clerkBearer, specialistBearer, procurementBearer}) {
            mockMvc.perform(get("/api/stock-transactions/export")
                            .header(HttpHeaders.AUTHORIZATION, nonMgr))
                    .andExpect(status().isForbidden());
        }

        // Specialist & Procurement cannot record transactions (403), but can read all (200)
        for (String readOnly : new String[]{specialistBearer, procurementBearer}) {
            mockMvc.perform(get("/api/stock-transactions")
                            .header(HttpHeaders.AUTHORIZATION, readOnly))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));
            mockMvc.perform(post("/api/stock-transactions")
                            .header(HttpHeaders.AUTHORIZATION, readOnly)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new StockTransactionRequest(
                                    "TX-FORBID", null, TransactionType.INBOUND, 1, sparePartId))))
                    .andExpect(status().isForbidden());
        }

        // Low-Stock Alerts restricted to Manager & Procurement Officer (Clerk & Specialist get 403)
        mockMvc.perform(get("/api/low-stock-alerts").header(HttpHeaders.AUTHORIZATION, clerkBearer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/low-stock-alerts").header(HttpHeaders.AUTHORIZATION, specialistBearer))
                .andExpect(status().isForbidden());

        // FK audit immutability: deleting referenced SparePart or WarehouseStaff returns HTTP 409
        mockMvc.perform(delete("/api/spare-parts/" + sparePartId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/staff/" + clerkId)
                        .header(HttpHeaders.AUTHORIZATION, managerBearer))
                .andExpect(status().isConflict());
    }

    private String login(String empNo, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(empNo, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private Long createStaff(String empNo, String name, Role role, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/staff")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StaffCreateRequest(empNo, name, role, password))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
