/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: shelf.model.ts - TypeScript interfaces for physical Shelf occupancy & SparePart relocation (US-03, US-12)
 */

export interface Shelf {
  id: number;
  shelfCode: string;
  aisleNumber: string;
  capacity: number;
  occupiedUnits: number;
  remainingCapacity: number;
  occupancyPercentage: number;
  storedPartCount: number;
}

export interface ShelfRequest {
  shelfCode: string;
  aisleNumber: string;
  capacity: number;
}

export interface PartRelocationRequest {
  targetShelfId: number;
}

export interface PartRelocationResponse {
  sparePartId: number;
  partNumber: string;
  partName: string;
  movedStockQuantity: number;
  sourceShelfId: number;
  sourceShelfCode: string;
  targetShelfId: number;
  targetShelfCode: string;
  targetShelfOccupancyPercentage: number;
}
