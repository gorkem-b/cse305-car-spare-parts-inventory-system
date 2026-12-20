/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: shelf.model.ts - TypeScript interfaces for physical Shelf storage concept (US-03)
 */

export interface Shelf {
  id: number;
  shelfCode: string;
  aisleNumber: string;
  capacity: number;
}

export interface ShelfRequest {
  shelfCode: string;
  aisleNumber: string;
  capacity: number;
}
