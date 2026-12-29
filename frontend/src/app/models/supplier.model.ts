/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: supplier.model.ts - TypeScript interfaces for Supplier vendor directory & M:N sourcing (US-10, US-11)
 */

export interface Supplier {
  id: number;
  companyName: string;
  phoneNumber: string;
  email: string;
  address: string;
  suppliedPartCount: number;
}

export interface SupplierRequest {
  companyName: string;
  phoneNumber: string;
  email: string;
  address: string;
}

export interface SupplierContactSummary {
  id: number;
  companyName: string;
  phoneNumber: string;
  email: string;
}
