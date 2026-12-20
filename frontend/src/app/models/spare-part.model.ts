/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: spare-part.model.ts - TypeScript interfaces for SparePart master catalog concept (US-04)
 */

export interface SparePart {
  id: number;
  partNumber: string;
  name: string;
  brand: string;
  unitPrice: number;
  stockQuantity: number;
  minimumStockLevel: number;
  categoryId: number;
  categoryName: string;
  shelfId: number;
  shelfCode: string;
  aisleNumber: string;
}

export interface SparePartRequest {
  partNumber: string;
  name: string;
  brand: string;
  unitPrice: number;
  stockQuantity: number;
  minimumStockLevel: number;
  categoryId: number;
  shelfId: number;
}
