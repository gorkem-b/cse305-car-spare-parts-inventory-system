-- Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
-- Author: Görkem Bozkaya - 251805044
-- File: V2__sprint2_stock_transactions.sql - Append-only StockTransaction schema with FKs & audit indexes (US-05 / TSK-201a)

-- ============================================================================
-- TSK-201a (US-05): StockTransaction table linking WarehouseStaff (1) and SparePart (1)
-- Enforces strictly positive quantity and append-only audit integrity via RESTRICT FKs.
-- ============================================================================
CREATE TABLE IF NOT EXISTS stock_transaction (
    id BIGSERIAL PRIMARY KEY,
    transaction_number VARCHAR(60) NOT NULL,
    transaction_date TIMESTAMP NOT NULL,
    transaction_type VARCHAR(20) NOT NULL,
    quantity INTEGER NOT NULL,
    spare_part_id BIGINT NOT NULL,
    warehouse_staff_id BIGINT NOT NULL,
    CONSTRAINT uk_stock_tx_number UNIQUE (transaction_number),
    CONSTRAINT chk_stock_tx_type CHECK (transaction_type IN ('INBOUND', 'OUTBOUND')),
    CONSTRAINT chk_stock_tx_qty_positive CHECK (quantity > 0),
    CONSTRAINT fk_stock_tx_spare_part FOREIGN KEY (spare_part_id)
        REFERENCES spare_part (id) ON DELETE RESTRICT,
    CONSTRAINT fk_stock_tx_staff FOREIGN KEY (warehouse_staff_id)
        REFERENCES warehouse_staff (id) ON DELETE RESTRICT
);

-- Indexes optimizing chronological audit log filtering (US-07 / TSK-205)
CREATE INDEX IF NOT EXISTS idx_stock_tx_date
    ON stock_transaction (transaction_date DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_stock_tx_spare_part_id
    ON stock_transaction (spare_part_id);

CREATE INDEX IF NOT EXISTS idx_stock_tx_staff_id
    ON stock_transaction (warehouse_staff_id);
