/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: vehicle-model.model.ts - TypeScript interfaces for VehicleModel catalog & M:N fitment (US-08, US-09)
 */

export interface VehicleModel {
  id: number;
  make: string;
  modelName: string;
  productionYear: number;
  compatiblePartCount: number;
}

export interface VehicleModelRequest {
  make: string;
  modelName: string;
  productionYear: number;
}
