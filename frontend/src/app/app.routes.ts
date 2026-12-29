/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: app.routes.ts - Release v1.0 route table mapping US-01 through US-12 feature views
 */
import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { CategoriesComponent } from './features/categories/categories.component';
import { LoginComponent } from './features/login/login.component';
import { LowStockAlertsComponent } from './features/low-stock-alerts/low-stock-alerts.component';
import { ShelvesComponent } from './features/shelves/shelves.component';
import { SparePartsComponent } from './features/spare-parts/spare-parts.component';
import { StaffComponent } from './features/staff/staff.component';
import { StockTransactionsComponent } from './features/stock-transactions/stock-transactions.component';
import { SuppliersComponent } from './features/suppliers/suppliers.component';
import { VehiclesComponent } from './features/vehicles/vehicles.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'spare-parts', component: SparePartsComponent, canActivate: [authGuard] },
  { path: 'stock-transactions', component: StockTransactionsComponent, canActivate: [authGuard] },
  { path: 'low-stock-alerts', component: LowStockAlertsComponent, canActivate: [authGuard] },
  { path: 'vehicles', component: VehiclesComponent, canActivate: [authGuard] },
  { path: 'suppliers', component: SuppliersComponent, canActivate: [authGuard] },
  { path: 'categories', component: CategoriesComponent, canActivate: [authGuard] },
  { path: 'shelves', component: ShelvesComponent, canActivate: [authGuard] },
  { path: 'staff', component: StaffComponent, canActivate: [authGuard] },
  { path: '', pathMatch: 'full', redirectTo: 'spare-parts' },
  { path: '**', redirectTo: 'spare-parts' }
];
