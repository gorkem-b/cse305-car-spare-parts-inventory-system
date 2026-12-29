/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: Sprint3FitmentSourcingAndNfrIntegrationTest.java - MockMvc & < 250 ms latency tests (US-08..US-12, EN-01)
 */
package com.adu.cse305.inventory.integration;

import com.adu.cse305.inventory.dto.CategoryRequest;
import com.adu.cse305.inventory.dto.LoginRequest;
import com.adu.cse305.inventory.dto.PartRelocationRequest;
import com.adu.cse305.inventory.dto.ShelfRequest;
import com.adu.cse305.inventory.dto.SparePartRequest;
import com.adu.cse305.inventory.dto.StaffCreateRequest;
import com.adu.cse305.inventory.dto.SupplierRequest;
import com.adu.cse305.inventory.dto.VehicleModelRequest;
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
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end MockMvc integration verification for Sprint #3 (US-08..US-12),
 * strict 4-role RBAC enforcement, and EN-01 / RSK-04 (< 250 ms fitment query latency).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Sprint3FitmentSourcingAndNfrIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sprint3VehicleFitmentSupplierSourcingShelfRelocationAndRbacFlow() throws Exception {
        String managerToken = loginAndGetToken("EMP-001", "Manager@123");
        registerStaff(managerToken, "EMP-301", "Clerk S3", Role.WAREHOUSE_CLERK, "Clerk@123");
        registerStaff(managerToken, "EMP-302", "Specialist S3", Role.PARTS_SPECIALIST, "Spec@123");
        registerStaff(managerToken, "EMP-303", "Procurement S3", Role.PROCUREMENT_OFFICER, "Proc@123");

        String clerkToken = loginAndGetToken("EMP-301", "Clerk@123");
        String specialistToken = loginAndGetToken("EMP-302", "Spec@123");
        String procurementToken = loginAndGetToken("EMP-303", "Proc@123");

        // Setup Category, two Shelves (capacity 50 and capacity 20), and a Low-Stock SparePart (stock 15, min 20)
        long catId = createCategory(managerToken, "Braking S3", " Pads & discs ");
        long shelfMain = createShelf(managerToken, "S3-A1", "Aisle-S3", 50);
        long shelfSmall = createShelf(managerToken, "S3-B1", "Aisle-S3", 20);
        long shelfTight = createShelf(managerToken, "S3-C1", "Aisle-S3", 10);

        long partId = createSparePart(
                managerToken, "S3-BRK-01", "Ceramic Pad Kit", "Brembo",
                new BigDecimal("64.50"), 15, 20, catId, shelfMain);

        // 1. US-08: Parts Specialist creates VehicleModel; Manager/Clerk/Procurement get 403 on Vehicle mutation
        VehicleModelRequest corollaReq = new VehicleModelRequest("  Toyota  ", "  Corolla  ", 2021);
        for (String forbiddenToken : new String[]{managerToken, clerkToken, procurementToken}) {
            mockMvc.perform(post("/api/vehicle-models")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(corollaReq)))
                    .andExpect(status().isForbidden());
        }

        MvcResult vmRes = mockMvc.perform(post("/api/vehicle-models")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(corollaReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.make").value("Toyota"))
                .andExpect(jsonPath("$.modelName").value("Corolla"))
                .andReturn();
        long vehicleId = objectMapper.readTree(vmRes.getResponse().getContentAsString()).get("id").asLong();

        // Case-folded & extra-space duplicate composite key -> HTTP 409 Conflict
        mockMvc.perform(post("/api/vehicle-models")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new VehicleModelRequest("  tOyOtA ", " COROLLA  ", 2021))))
                .andExpect(status().isConflict());

        // 2. US-09: Parts Specialist links SparePart <-> VehicleModel; duplicate pair -> HTTP 409
        mockMvc.perform(post("/api/spare-parts/" + partId + "/compatible-vehicles/" + vehicleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/spare-parts/" + partId + "/compatible-vehicles/" + vehicleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/spare-parts/" + partId + "/compatible-vehicles/" + vehicleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken))
                .andExpect(status().isConflict());

        // All roles can query mechanic fitment returning compatible part, live stockQuantity (15), and shelfCode (S3-A1)
        mockMvc.perform(get("/api/vehicle-models/" + vehicleId + "/compatible-parts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].partNumber").value("S3-BRK-01"))
                .andExpect(jsonPath("$[0].stockQuantity").value(15))
                .andExpect(jsonPath("$[0].shelfCode").value("S3-A1"));

        // 3. US-10: Procurement Officer creates Supplier; malformed contact -> HTTP 400; other roles -> HTTP 403
        SupplierRequest validSupplier = new SupplierRequest(
                "Brembo Official Distribution", "+90 216 555 4040", "supply@brembo-dist.com", "Tuzla OSB, Istanbul");

        for (String forbiddenToken : new String[]{managerToken, clerkToken, specialistToken}) {
            mockMvc.perform(post("/api/suppliers")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validSupplier)))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(post("/api/suppliers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + procurementToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SupplierRequest("Bad Vendor", "123", "not-an-email", "Addr"))))
                .andExpect(status().isBadRequest());

        MvcResult supRes = mockMvc.perform(post("/api/suppliers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + procurementToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSupplier)))
                .andExpect(status().isCreated())
                .andReturn();
        long supplierId = objectMapper.readTree(supRes.getResponse().getContentAsString()).get("id").asLong();

        // Update supplier contact
        mockMvc.perform(put("/api/suppliers/" + supplierId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + procurementToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SupplierRequest(
                                "Brembo Official Distribution", "+90 216 555 4041",
                                "orders@brembo-dist.com", "Tuzla OSB, Istanbul"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("orders@brembo-dist.com"));

        // 4. US-11: Link Supplier to SparePart & verify supplier phone + email embedded directly in Low-Stock Alert row
        mockMvc.perform(post("/api/spare-parts/" + partId + "/suppliers/" + supplierId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + procurementToken))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/low-stock-alerts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + procurementToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].partNumber").value("S3-BRK-01"))
                .andExpect(jsonPath("$[0].linkedSuppliers", hasSize(1)))
                .andExpect(jsonPath("$[0].linkedSuppliers[0].companyName").value("Brembo Official Distribution"))
                .andExpect(jsonPath("$[0].linkedSuppliers[0].phoneNumber").value("+90 216 555 4041"))
                .andExpect(jsonPath("$[0].linkedSuppliers[0].email").value("orders@brembo-dist.com"));

        // 5. US-12: Check initial shelf occupancy % (15 / 50 = 30.0%) and relocate SparePart
        mockMvc.perform(get("/api/shelves/" + shelfMain)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.occupiedUnits").value(15))
                .andExpect(jsonPath("$.occupancyPercentage").value(30.0));

        // Clerk attempting relocation -> HTTP 403
        mockMvc.perform(post("/api/spare-parts/" + partId + "/relocate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PartRelocationRequest(shelfSmall))))
                .andExpect(status().isForbidden());

        // Manager relocating 15 units onto shelfTight (capacity 10) -> HTTP 422 rollback, original shelf S3-A1 preserved
        mockMvc.perform(post("/api/spare-parts/" + partId + "/relocate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PartRelocationRequest(shelfTight))))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(get("/api/spare-parts/" + partId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shelfCode").value("S3-A1"));

        // Valid relocation onto shelfSmall (capacity 20 -> 15/20 = 75.0% occupancy, shelfMain drops to 0.0%)
        mockMvc.perform(post("/api/spare-parts/" + partId + "/relocate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PartRelocationRequest(shelfSmall))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceShelfCode").value("S3-A1"))
                .andExpect(jsonPath("$.targetShelfCode").value("S3-B1"))
                .andExpect(jsonPath("$.targetShelfOccupancyPercentage").value(75.0));

        mockMvc.perform(get("/api/shelves/" + shelfMain)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(jsonPath("$.occupancyPercentage").value(0.0));

        // Clean unlink & delete verification
        mockMvc.perform(delete("/api/spare-parts/" + partId + "/compatible-vehicles/" + vehicleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/vehicle-models/" + vehicleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/spare-parts/" + partId + "/suppliers/" + supplierId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + procurementToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/suppliers/" + supplierId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + procurementToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void nonFunctionalFitmentAndCatalogQueriesMeetSub250MillisecondLatencyTarget() throws Exception {
        String managerToken = loginAndGetToken("EMP-001", "Manager@123");
        registerStaff(managerToken, "EMP-310", "Perf Specialist", Role.PARTS_SPECIALIST, "Spec@123");
        String specialistToken = loginAndGetToken("EMP-310", "Spec@123");

        long catId = createCategory(managerToken, "Perf Category", "NFR latency benchmark dataset");
        long shelfId = createShelf(managerToken, "PERF-S1", "Aisle-PERF", 5000);

        List<Long> partIds = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            partIds.add(createSparePart(
                    managerToken,
                    String.format("PRF-PRT-%03d", i),
                    "Performance Benchmark Part " + i,
                    (i % 2 == 0) ? "Bosch" : "Denso",
                    new BigDecimal("42.00"),
                    10,
                    3,
                    catId,
                    shelfId));
        }

        List<Long> vehicleIds = new ArrayList<>();
        for (int v = 1; v <= 15; v++) {
            MvcResult res = mockMvc.perform(post("/api/vehicle-models")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new VehicleModelRequest("Make-" + (v % 5), "Model-" + v, 2015 + (v % 10)))))
                    .andExpect(status().isCreated())
                    .andReturn();
            long vmId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
            vehicleIds.add(vmId);

            for (int k = 0; k < 6; k++) {
                long pid = partIds.get((v * 2 + k) % partIds.size());
                mockMvc.perform(post("/api/spare-parts/" + pid + "/compatible-vehicles/" + vmId)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken))
                        .andExpect(status().isCreated());
            }
        }

        // Measure 15 M:N fitment lookup queries + 10 catalog search queries (EN-01 / RSK-04: each < 250 ms)
        long maxElapsedMs = 0L;
        for (Long vmId : vehicleIds) {
            long startNs = System.nanoTime();
            mockMvc.perform(get("/api/vehicle-models/" + vmId + "/compatible-parts")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(6)));
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            if (elapsedMs > maxElapsedMs) {
                maxElapsedMs = elapsedMs;
            }
            assertTrue(elapsedMs < 250L,
                    "Fitment M:N lookup latency (" + elapsedMs + " ms) exceeded 250 ms NFR threshold.");
        }

        for (int q = 0; q < 10; q++) {
            long startNs = System.nanoTime();
            mockMvc.perform(get("/api/spare-parts").param("q", "Bosch")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                    .andExpect(status().isOk());
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            assertTrue(elapsedMs < 250L,
                    "Catalog keyword search latency (" + elapsedMs + " ms) exceeded 250 ms NFR threshold.");
        }
    }

    private String loginAndGetToken(String employeeNumber, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(employeeNumber, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    private void registerStaff(String managerToken, String empNo, String name, Role role, String pwd) throws Exception {
        mockMvc.perform(post("/api/staff")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StaffCreateRequest(empNo, name, role, pwd))))
                .andExpect(status().isCreated());
    }

    private long createCategory(String token, String name, String desc) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest(name, desc))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createShelf(String token, String code, String aisle, int capacity) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/shelves")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ShelfRequest(code, aisle, capacity))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createSparePart(
            String token,
            String partNo,
            String name,
            String brand,
            BigDecimal price,
            int qty,
            int minLvl,
            long catId,
            long shelfId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/spare-parts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SparePartRequest(partNo, name, brand, price, qty, minLvl, catId, shelfId))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
