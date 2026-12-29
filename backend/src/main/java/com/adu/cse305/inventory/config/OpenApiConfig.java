/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: OpenApiConfig.java - Springdoc OpenAPI 3 specification with Bearer JWT authentication scheme
 */
package com.adu.cse305.inventory.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures interactive Swagger UI documentation (/swagger-ui.html) satisfying Extended DoD Gate #4.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Bean
    public OpenAPI inventoryOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Car Spare Parts Inventory Control System API — Release v1.0 (PSI #3)")
                        .version("1.0.0")
                        .description("RESTful API for CSE305 Software Engineering Full Release v1.0 (Sprints #1–#3) covering "
                                + "US-01 (WarehouseStaff Auth & RBAC), US-02 (Category CRUD), "
                                + "US-03 & US-12 (Shelf Configuration, Occupancy % & Part Relocation), "
                                + "US-04 (SparePart Master Catalog), US-05 (Atomic INBOUND/OUTBOUND StockTransactions), "
                                + "US-06 & US-11 (Low-Stock Alerts Watchlist with Linked Supplier Contacts), "
                                + "US-07 (Chronological Audit Log & CSV Export), "
                                + "US-08 & US-09 (VehicleModel Catalog & M:N Fitment Matrix), and "
                                + "US-10 (Supplier Vendor Directory).")
                        .contact(new Contact()
                                .name("Görkem Bozkaya (251805044)")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(
                                SECURITY_SCHEME_NAME,
                                new SecurityScheme()
                                        .name(SECURITY_SCHEME_NAME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste the JWT token returned by POST /api/auth/login")
                        ));
    }
}
