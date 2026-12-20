/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: StockTransactionConcurrencyIntegrationTest.java - Multi-threaded row-lock test preventing negative stock (TSK-202b)
 */
package com.adu.cse305.inventory.integration;

import com.adu.cse305.inventory.dto.CategoryRequest;
import com.adu.cse305.inventory.dto.LoginRequest;
import com.adu.cse305.inventory.dto.ShelfRequest;
import com.adu.cse305.inventory.dto.SparePartRequest;
import com.adu.cse305.inventory.dto.StockTransactionRequest;
import com.adu.cse305.inventory.entity.SparePart;
import com.adu.cse305.inventory.entity.TransactionType;
import com.adu.cse305.inventory.repository.CategoryRepository;
import com.adu.cse305.inventory.repository.ShelfRepository;
import com.adu.cse305.inventory.repository.SparePartRepository;
import com.adu.cse305.inventory.repository.StockTransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Intentionally runs WITHOUT @Transactional so two concurrent worker threads execute in independent
 * database transactions contending on the PESSIMISTIC_WRITE lock on SparePart (US-05 BDD #2 / RSK-01).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StockTransactionConcurrencyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private StockTransactionRepository stockTransactionRepository;
    @Autowired
    private SparePartRepository sparePartRepository;
    @Autowired
    private ShelfRepository shelfRepository;
    @Autowired
    private CategoryRepository categoryRepository;

    @AfterEach
    void cleanUpCommittedRows() {
        stockTransactionRepository.deleteAll();
        sparePartRepository.deleteAll();
        shelfRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void twoConcurrentOutboundRequestsExceedingStockCommitOnlyOneAndPreventNegativeStock() throws Exception {
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("EMP-001", "Manager@123"))))
                .andExpect(status().isOk())
                .andReturn();
        String managerBearer = "Bearer " + objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();

        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("Suspension", "Shocks & springs"))))
                .andExpect(status().isCreated())
                .andReturn();
        long catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult shelfRes = mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest("CONC-S1", "Aisle-C", 100))))
                .andExpect(status().isCreated())
                .andReturn();
        long shelfId = objectMapper.readTree(shelfRes.getResponse().getContentAsString()).get("id").asLong();

        // Seed SparePart with initial stockQuantity = 10
        MvcResult partRes = mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, managerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SparePartRequest(
                                "CONC-PART-1", "Front Shock Absorber", "KYB",
                                new BigDecimal("72.00"), 10, 4, catId, shelfId))))
                .andExpect(status().isCreated())
                .andReturn();
        long partId = objectMapper.readTree(partRes.getResponse().getContentAsString()).get("id").asLong();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startGun = new CountDownLatch(1);
        List<Integer> statuses = Collections.synchronizedList(new ArrayList<>());

        try {
            Future<?> t1 = pool.submit(() -> executeOutbound(managerBearer, "TX-CONC-1", partId, 7, readyLatch, startGun, statuses));
            Future<?> t2 = pool.submit(() -> executeOutbound(managerBearer, "TX-CONC-2", partId, 7, readyLatch, startGun, statuses));

            readyLatch.await(5, TimeUnit.SECONDS);
            startGun.countDown();
            t1.get(15, TimeUnit.SECONDS);
            t2.get(15, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        Collections.sort(statuses);
        assertEquals(List.of(201, 422), statuses);

        SparePart finalPart = sparePartRepository.findById(partId).orElseThrow();
        assertEquals(3, finalPart.getStockQuantity());
        assertEquals(1L, stockTransactionRepository.count());
    }

    private void executeOutbound(
            String bearer,
            String txNumber,
            long partId,
            int quantity,
            CountDownLatch readyLatch,
            CountDownLatch startGun,
            List<Integer> statuses) {
        try {
            String body = objectMapper.writeValueAsString(
                    new StockTransactionRequest(txNumber, null, TransactionType.OUTBOUND, quantity, partId));
            readyLatch.countDown();
            startGun.await(5, TimeUnit.SECONDS);

            MvcResult res = mockMvc.perform(post("/api/stock-transactions")
                            .header(HttpHeaders.AUTHORIZATION, bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andReturn();
            statuses.add(res.getResponse().getStatus());
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
