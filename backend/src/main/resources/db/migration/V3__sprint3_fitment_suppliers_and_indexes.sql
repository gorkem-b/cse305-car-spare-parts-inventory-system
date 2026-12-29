-- Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
-- Author: Görkem Bozkaya - 251805044
-- File: V3__sprint3_fitment_suppliers_and_indexes.sql - VehicleModel, Supplier, M:N join tables, and EN-01 composite indexes

-- ============================================================================
-- TSK-301a (US-08): VehicleModel catalog with normalized composite uniqueness
-- ============================================================================
CREATE TABLE IF NOT EXISTS vehicle_model (
    id BIGSERIAL PRIMARY KEY,
    make VARCHAR(100) NOT NULL,
    model_name VARCHAR(120) NOT NULL,
    production_year INTEGER NOT NULL,
    normalized_make VARCHAR(100) NOT NULL,
    normalized_model_name VARCHAR(120) NOT NULL,
    CONSTRAINT chk_vehicle_prod_year CHECK (production_year BETWEEN 1950 AND 2100),
    CONSTRAINT uk_vehicle_model_composite UNIQUE (normalized_make, normalized_model_name, production_year)
);

-- ============================================================================
-- TSK-302a (US-09): SparePart -- Is-compatible-with -- VehicleModel (M:N)
-- Composite primary key prevents duplicate fitment pairs.
-- ============================================================================
CREATE TABLE IF NOT EXISTS spare_part_vehicle_model (
    spare_part_id BIGINT NOT NULL,
    vehicle_model_id BIGINT NOT NULL,
    CONSTRAINT pk_spare_part_vehicle_model PRIMARY KEY (spare_part_id, vehicle_model_id),
    CONSTRAINT fk_spvm_spare_part FOREIGN KEY (spare_part_id)
        REFERENCES spare_part (id) ON DELETE CASCADE,
    CONSTRAINT fk_spvm_vehicle_model FOREIGN KEY (vehicle_model_id)
        REFERENCES vehicle_model (id) ON DELETE CASCADE
);

-- ============================================================================
-- TSK-303a (US-10): Supplier vendor directory with unique email & companyName
-- ============================================================================
CREATE TABLE IF NOT EXISTS supplier (
    id BIGSERIAL PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    phone_number VARCHAR(40) NOT NULL,
    email VARCHAR(160) NOT NULL,
    address VARCHAR(300) NOT NULL,
    CONSTRAINT uk_supplier_email UNIQUE (email)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_supplier_company_name_lower
    ON supplier (LOWER(company_name));

-- ============================================================================
-- TSK-304a (US-11): Supplier -- Supplies -- SparePart (M:N)
-- Composite primary key prevents duplicate vendor-part sourcing pairs.
-- ============================================================================
CREATE TABLE IF NOT EXISTS supplier_spare_part (
    spare_part_id BIGINT NOT NULL,
    supplier_id BIGINT NOT NULL,
    CONSTRAINT pk_supplier_spare_part PRIMARY KEY (spare_part_id, supplier_id),
    CONSTRAINT fk_ssp_spare_part FOREIGN KEY (spare_part_id)
        REFERENCES spare_part (id) ON DELETE CASCADE,
    CONSTRAINT fk_ssp_supplier FOREIGN KEY (supplier_id)
        REFERENCES supplier (id) ON DELETE CASCADE
);

-- ============================================================================
-- TSK-306 (EN-01 / RSK-04): Composite B-tree indexes for < 250 ms latency
-- ============================================================================
CREATE INDEX IF NOT EXISTS idx_spvm_vehicle_part
    ON spare_part_vehicle_model (vehicle_model_id, spare_part_id);

CREATE INDEX IF NOT EXISTS idx_ssp_supplier_part
    ON supplier_spare_part (supplier_id, spare_part_id);

CREATE INDEX IF NOT EXISTS idx_vehicle_search
    ON vehicle_model (normalized_make, normalized_model_name, production_year DESC);

CREATE INDEX IF NOT EXISTS idx_stock_tx_part_date
    ON stock_transaction (spare_part_id, transaction_date DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_stock_tx_staff_date
    ON stock_transaction (warehouse_staff_id, transaction_date DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_spare_part_shelf_stock
    ON spare_part (shelf_id, stock_quantity);
