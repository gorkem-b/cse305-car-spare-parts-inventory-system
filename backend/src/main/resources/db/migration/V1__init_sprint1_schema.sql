-- Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
-- Author: Görkem Bozkaya - 251805044
-- File: V1__init_sprint1_schema.sql - PostgreSQL 15 DDL schema for Sprint #1 entities (US-01 to US-04)

-- ============================================================================
-- TSK-101 (US-01): WarehouseStaff table with unique employeeNumber and 4 roles
-- ============================================================================
CREATE TABLE IF NOT EXISTS warehouse_staff (
    id BIGSERIAL PRIMARY KEY,
    employee_number VARCHAR(50) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    role VARCHAR(40) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    CONSTRAINT uk_warehouse_staff_employee_number UNIQUE (employee_number),
    CONSTRAINT chk_warehouse_staff_role CHECK (
        role IN (
            'WAREHOUSE_MANAGER',
            'WAREHOUSE_CLERK',
            'PARTS_SPECIALIST',
            'PROCUREMENT_OFFICER'
        )
    )
);

-- ============================================================================
-- TSK-103 (US-02): Category table with case-insensitive unique categoryName
-- ============================================================================
CREATE TABLE IF NOT EXISTS category (
    id BIGSERIAL PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL,
    description TEXT
);

-- Functional unique index enforcing case-insensitive uniqueness on categoryName
CREATE UNIQUE INDEX IF NOT EXISTS uk_category_name_lower
    ON category (LOWER(category_name));

-- ============================================================================
-- TSK-105 (US-03): Shelf table with unique shelfCode and positive capacity > 0
-- ============================================================================
CREATE TABLE IF NOT EXISTS shelf (
    id BIGSERIAL PRIMARY KEY,
    shelf_code VARCHAR(50) NOT NULL,
    aisle_number VARCHAR(50) NOT NULL,
    capacity INTEGER NOT NULL,
    CONSTRAINT uk_shelf_code UNIQUE (shelf_code),
    CONSTRAINT chk_shelf_capacity_positive CHECK (capacity > 0)
);

CREATE INDEX IF NOT EXISTS idx_shelf_aisle_number
    ON shelf (aisle_number);

-- ============================================================================
-- TSK-107a (US-04): SparePart table with non-null FKs to Category (1) & Shelf (1)
-- ============================================================================
CREATE TABLE IF NOT EXISTS spare_part (
    id BIGSERIAL PRIMARY KEY,
    part_number VARCHAR(80) NOT NULL,
    name VARCHAR(150) NOT NULL,
    brand VARCHAR(100) NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    stock_quantity INTEGER NOT NULL,
    minimum_stock_level INTEGER NOT NULL,
    category_id BIGINT NOT NULL,
    shelf_id BIGINT NOT NULL,
    CONSTRAINT uk_spare_part_number UNIQUE (part_number),
    CONSTRAINT chk_spare_part_unit_price CHECK (unit_price >= 0),
    CONSTRAINT chk_spare_part_stock_quantity CHECK (stock_quantity >= 0),
    CONSTRAINT chk_spare_part_min_stock_level CHECK (minimum_stock_level >= 0),
    CONSTRAINT fk_spare_part_category FOREIGN KEY (category_id)
        REFERENCES category (id) ON DELETE RESTRICT,
    CONSTRAINT fk_spare_part_shelf FOREIGN KEY (shelf_id)
        REFERENCES shelf (id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_spare_part_category_id
    ON spare_part (category_id);

CREATE INDEX IF NOT EXISTS idx_spare_part_shelf_id
    ON spare_part (shelf_id);
