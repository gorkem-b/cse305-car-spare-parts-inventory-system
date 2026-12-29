/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: inventory-api.service.ts - Typed HttpClient wrapper for all Sprint #1, Sprint #2, and Sprint #3 endpoints
 */
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { StaffCreateRequest, StaffUpdateRequest, WarehouseStaff } from '../models/staff.model';
import { Category, CategoryRequest } from '../models/category.model';
import { PartRelocationResponse, Shelf, ShelfRequest } from '../models/shelf.model';
import { SparePart, SparePartRequest } from '../models/spare-part.model';
import {
  LowStockAlert,
  StockTransaction,
  StockTransactionFilter,
  StockTransactionRequest
} from '../models/stock-transaction.model';
import { VehicleModel, VehicleModelRequest } from '../models/vehicle-model.model';
import { Supplier, SupplierRequest } from '../models/supplier.model';

@Injectable({ providedIn: 'root' })
export class InventoryApiService {
  private readonly baseUrl = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  // ==================== US-01: WarehouseStaff Endpoints ====================
  getMyProfile(): Observable<WarehouseStaff> {
    return this.http.get<WarehouseStaff>(`${this.baseUrl}/staff/me`);
  }

  listStaff(): Observable<WarehouseStaff[]> {
    return this.http.get<WarehouseStaff[]>(`${this.baseUrl}/staff`);
  }

  createStaff(payload: StaffCreateRequest): Observable<WarehouseStaff> {
    return this.http.post<WarehouseStaff>(`${this.baseUrl}/staff`, payload);
  }

  updateStaff(id: number, payload: StaffUpdateRequest): Observable<WarehouseStaff> {
    return this.http.put<WarehouseStaff>(`${this.baseUrl}/staff/${id}`, payload);
  }

  deleteStaff(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/staff/${id}`);
  }

  // ==================== US-02: Category Endpoints ====================
  listCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(`${this.baseUrl}/categories`);
  }

  createCategory(payload: CategoryRequest): Observable<Category> {
    return this.http.post<Category>(`${this.baseUrl}/categories`, payload);
  }

  updateCategory(id: number, payload: CategoryRequest): Observable<Category> {
    return this.http.put<Category>(`${this.baseUrl}/categories/${id}`, payload);
  }

  deleteCategory(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/categories/${id}`);
  }

  // ==================== US-03 & US-12: Shelf & Occupancy Endpoints ====================
  listShelves(aisleNumber?: string): Observable<Shelf[]> {
    let params = new HttpParams();
    if (aisleNumber && aisleNumber.trim().length > 0) {
      params = params.set('aisleNumber', aisleNumber.trim());
    }
    return this.http.get<Shelf[]>(`${this.baseUrl}/shelves`, { params });
  }

  createShelf(payload: ShelfRequest): Observable<Shelf> {
    return this.http.post<Shelf>(`${this.baseUrl}/shelves`, payload);
  }

  updateShelf(id: number, payload: ShelfRequest): Observable<Shelf> {
    return this.http.put<Shelf>(`${this.baseUrl}/shelves/${id}`, payload);
  }

  deleteShelf(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/shelves/${id}`);
  }

  // ==================== US-04 & US-12: SparePart & Relocation Endpoints ====================
  searchSpareParts(query?: string, categoryId?: number | null): Observable<SparePart[]> {
    let params = new HttpParams();
    if (query && query.trim().length > 0) {
      params = params.set('q', query.trim());
    }
    if (categoryId !== null && categoryId !== undefined) {
      params = params.set('categoryId', String(categoryId));
    }
    return this.http.get<SparePart[]>(`${this.baseUrl}/spare-parts`, { params });
  }

  createSparePart(payload: SparePartRequest): Observable<SparePart> {
    return this.http.post<SparePart>(`${this.baseUrl}/spare-parts`, payload);
  }

  updateSparePart(id: number, payload: SparePartRequest): Observable<SparePart> {
    return this.http.put<SparePart>(`${this.baseUrl}/spare-parts/${id}`, payload);
  }

  deleteSparePart(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/spare-parts/${id}`);
  }

  relocateSparePart(partId: number, targetShelfId: number): Observable<PartRelocationResponse> {
    return this.http.post<PartRelocationResponse>(`${this.baseUrl}/spare-parts/${partId}/relocate`, {
      targetShelfId
    });
  }

  // ==================== US-05 & US-07: StockTransaction & Audit Endpoints ====================
  recordStockTransaction(payload: StockTransactionRequest): Observable<StockTransaction> {
    return this.http.post<StockTransaction>(`${this.baseUrl}/stock-transactions`, payload);
  }

  listStockTransactions(filter: StockTransactionFilter = {}): Observable<StockTransaction[]> {
    return this.http.get<StockTransaction[]>(`${this.baseUrl}/stock-transactions`, {
      params: this.buildTransactionParams(filter)
    });
  }

  exportAuditCsv(filter: StockTransactionFilter = {}): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/stock-transactions/export`, {
      params: this.buildTransactionParams(filter),
      responseType: 'blob'
    });
  }

  // ==================== US-06 & US-11: Low-Stock Alert Watchlist Endpoint ====================
  getLowStockAlerts(): Observable<LowStockAlert[]> {
    return this.http.get<LowStockAlert[]>(`${this.baseUrl}/low-stock-alerts`);
  }

  // ==================== US-08 & US-09: VehicleModel & Fitment Matrix Endpoints ====================
  listVehicleModels(query?: string): Observable<VehicleModel[]> {
    let params = new HttpParams();
    if (query && query.trim().length > 0) {
      params = params.set('q', query.trim());
    }
    return this.http.get<VehicleModel[]>(`${this.baseUrl}/vehicle-models`, { params });
  }

  createVehicleModel(payload: VehicleModelRequest): Observable<VehicleModel> {
    return this.http.post<VehicleModel>(`${this.baseUrl}/vehicle-models`, payload);
  }

  updateVehicleModel(id: number, payload: VehicleModelRequest): Observable<VehicleModel> {
    return this.http.put<VehicleModel>(`${this.baseUrl}/vehicle-models/${id}`, payload);
  }

  deleteVehicleModel(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/vehicle-models/${id}`);
  }

  listCompatiblePartsForVehicle(vehicleId: number): Observable<SparePart[]> {
    return this.http.get<SparePart[]>(`${this.baseUrl}/vehicle-models/${vehicleId}/compatible-parts`);
  }

  listCompatibleVehiclesForPart(partId: number): Observable<VehicleModel[]> {
    return this.http.get<VehicleModel[]>(`${this.baseUrl}/spare-parts/${partId}/compatible-vehicles`);
  }

  linkPartToVehicle(partId: number, vehicleId: number): Observable<VehicleModel> {
    return this.http.post<VehicleModel>(
      `${this.baseUrl}/spare-parts/${partId}/compatible-vehicles/${vehicleId}`,
      {}
    );
  }

  unlinkPartFromVehicle(partId: number, vehicleId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.baseUrl}/spare-parts/${partId}/compatible-vehicles/${vehicleId}`
    );
  }

  // ==================== US-10 & US-11: Supplier & Sourcing Matrix Endpoints ====================
  listSuppliers(query?: string): Observable<Supplier[]> {
    let params = new HttpParams();
    if (query && query.trim().length > 0) {
      params = params.set('q', query.trim());
    }
    return this.http.get<Supplier[]>(`${this.baseUrl}/suppliers`, { params });
  }

  createSupplier(payload: SupplierRequest): Observable<Supplier> {
    return this.http.post<Supplier>(`${this.baseUrl}/suppliers`, payload);
  }

  updateSupplier(id: number, payload: SupplierRequest): Observable<Supplier> {
    return this.http.put<Supplier>(`${this.baseUrl}/suppliers/${id}`, payload);
  }

  deleteSupplier(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/suppliers/${id}`);
  }

  listPartsForSupplier(supplierId: number): Observable<SparePart[]> {
    return this.http.get<SparePart[]>(`${this.baseUrl}/suppliers/${supplierId}/spare-parts`);
  }

  listSuppliersForPart(partId: number): Observable<Supplier[]> {
    return this.http.get<Supplier[]>(`${this.baseUrl}/spare-parts/${partId}/suppliers`);
  }

  linkSupplierToPart(partId: number, supplierId: number): Observable<Supplier> {
    return this.http.post<Supplier>(
      `${this.baseUrl}/spare-parts/${partId}/suppliers/${supplierId}`,
      {}
    );
  }

  unlinkSupplierFromPart(partId: number, supplierId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.baseUrl}/spare-parts/${partId}/suppliers/${supplierId}`
    );
  }

  private buildTransactionParams(filter: StockTransactionFilter): HttpParams {
    let params = new HttpParams();
    if (filter.startDate && filter.startDate.trim().length > 0) {
      params = params.set('startDate', filter.startDate.trim());
    }
    if (filter.endDate && filter.endDate.trim().length > 0) {
      params = params.set('endDate', filter.endDate.trim());
    }
    if (filter.partNumber && filter.partNumber.trim().length > 0) {
      params = params.set('partNumber', filter.partNumber.trim());
    }
    if (filter.employeeNumber && filter.employeeNumber.trim().length > 0) {
      params = params.set('employeeNumber', filter.employeeNumber.trim());
    }
    if (filter.transactionType && filter.transactionType.trim().length > 0) {
      params = params.set('transactionType', filter.transactionType.trim());
    }
    return params;
  }
}
