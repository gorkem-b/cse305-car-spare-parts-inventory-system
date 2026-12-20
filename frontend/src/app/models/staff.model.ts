/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: staff.model.ts - TypeScript interfaces for WarehouseStaff and RBAC roles (US-01)
 */

export type Role =
  | 'WAREHOUSE_MANAGER'
  | 'WAREHOUSE_CLERK'
  | 'PARTS_SPECIALIST'
  | 'PROCUREMENT_OFFICER';

export const ROLE_LABELS: Record<Role, string> = {
  WAREHOUSE_MANAGER: 'Warehouse Manager',
  WAREHOUSE_CLERK: 'Warehouse Clerk',
  PARTS_SPECIALIST: 'Parts Specialist',
  PROCUREMENT_OFFICER: 'Procurement Officer'
};

export const ALL_ROLES: Role[] = [
  'WAREHOUSE_MANAGER',
  'WAREHOUSE_CLERK',
  'PARTS_SPECIALIST',
  'PROCUREMENT_OFFICER'
];

export interface WarehouseStaff {
  id: number;
  employeeNumber: string;
  fullName: string;
  role: Role;
}

export interface LoginRequest {
  employeeNumber: string;
  password: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  id: number;
  employeeNumber: string;
  fullName: string;
  role: Role;
}

export interface StaffCreateRequest {
  employeeNumber: string;
  fullName: string;
  role: Role;
  password: string;
}

export interface StaffUpdateRequest {
  employeeNumber: string;
  fullName: string;
  role: Role;
  password?: string | null;
}
