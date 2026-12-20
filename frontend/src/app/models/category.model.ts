/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: category.model.ts - TypeScript interfaces for Category domain concept (US-02)
 */

export interface Category {
  id: number;
  categoryName: string;
  description: string | null;
}

export interface CategoryRequest {
  categoryName: string;
  description: string | null;
}
