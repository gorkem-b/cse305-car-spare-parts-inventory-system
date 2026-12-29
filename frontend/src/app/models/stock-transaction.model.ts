/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: stock-transaction.model.ts - TypeScript interfaces for StockTransaction and Supplier-enriched LowStockAlert
 */
import { Role } from './staff.model';
import { SupplierContactSummary } from './supplier.model';

export type TransactionType = 'INBOUND' | 'OUTBOUND';

export type AlertSeverity = 'OUT_OF_STOCK' | 'CRITICAL' | 'LOW_STOCK';

export interface StockTransaction {
  id: number;
  transactionNumber: string;
  date: string;
  transactionType: TransactionType;
  quantity: number;
  currentPartStockQuantity: number;
  sparePartId: number;
  partNumber: string;
  partName: string;
  warehouseStaffId: number;
  employeeNumber: string;
  employeeFullName: string;
  employeeRole: Role;
}

export interface StockTransactionRequest {
  transactionNumber?: string | null;
  date?: string | null;
  transactionType: TransactionType;
  quantity: number;
  sparePartId: number;
}

export interface StockTransactionFilter {
  startDate?: string;
  endDate?: string;
  partNumber?: string;
  employeeNumber?: string;
  transactionType?: string;
}

export interface LowStockAlert {
  sparePartId: number;
  partNumber: string;
  name: string;
  brand: string;
  categoryName: string;
  shelfCode: string;
  aisleNumber: string;
  unitPrice: number;
  stockQuantity: number;
  minimumStockLevel: number;
  shortageAmount: number;
  severity: AlertSeverity;
  linkedSuppliers: SupplierContactSummary[];
}
