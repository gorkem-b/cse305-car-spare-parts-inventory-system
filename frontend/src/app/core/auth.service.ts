/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: auth.service.ts - Manages JWT session state and full 4-role x 7-entity RBAC permissions (US-01..US-12)
 */
import { Injectable, computed, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthResponse, LoginRequest, ROLE_LABELS, Role } from '../models/staff.model';

const STORAGE_KEY = 'cse305_sprint1_auth_session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly sessionSignal = signal<AuthResponse | null>(this.readStoredSession());

  /** Exposes reactive authenticated session details to UI components. */
  readonly currentSession = this.sessionSignal.asReadonly();
  readonly isLoggedIn = computed(() => this.sessionSignal() !== null);
  readonly currentRole = computed<Role | null>(() => this.sessionSignal()?.role ?? null);

  /** RBAC Matrix helpers strictly aligned with Assignment #2 Section 4 (Page 6): */
  readonly isWarehouseManager = computed(() => this.currentRole() === 'WAREHOUSE_MANAGER');

  readonly canMutateCategory = computed(() => {
    const r = this.currentRole();
    return r === 'WAREHOUSE_MANAGER' || r === 'WAREHOUSE_CLERK';
  });

  readonly canMutateShelf = computed(() => {
    const r = this.currentRole();
    return r === 'WAREHOUSE_MANAGER' || r === 'WAREHOUSE_CLERK';
  });

  readonly canCreateOrUpdateSparePart = computed(() => {
    const r = this.currentRole();
    return r === 'WAREHOUSE_MANAGER' || r === 'WAREHOUSE_CLERK';
  });

  readonly canDeleteSparePart = computed(() => this.currentRole() === 'WAREHOUSE_MANAGER');

  /** Sprint #2 RBAC Matrix helpers: */
  readonly canRecordStockTransaction = computed(() => {
    const r = this.currentRole();
    return r === 'WAREHOUSE_MANAGER' || r === 'WAREHOUSE_CLERK';
  });

  readonly isClerkOwnTxScoped = computed(() => this.currentRole() === 'WAREHOUSE_CLERK');

  readonly canExportAuditCsv = computed(() => this.currentRole() === 'WAREHOUSE_MANAGER');

  readonly canViewLowStockAlerts = computed(() => {
    const r = this.currentRole();
    return r === 'WAREHOUSE_MANAGER' || r === 'PROCUREMENT_OFFICER';
  });

  /** Sprint #3 RBAC Matrix helpers (US-08..US-12): */
  readonly canMutateVehicleAndFitment = computed(() => this.currentRole() === 'PARTS_SPECIALIST');

  readonly canMutateSupplierAndSourcing = computed(() => this.currentRole() === 'PROCUREMENT_OFFICER');

  readonly canRelocateSparePart = computed(() => this.currentRole() === 'WAREHOUSE_MANAGER');

  constructor(
    private readonly http: HttpClient,
    private readonly router: Router
  ) {}

  login(credentials: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${environment.apiUrl}/auth/login`, credentials).pipe(
      tap((session) => {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
        this.sessionSignal.set(session);
      })
    );
  }

  logout(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.sessionSignal.set(null);
    void this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return this.sessionSignal()?.token ?? null;
  }

  formatRole(role: Role | null): string {
    return role ? ROLE_LABELS[role] : '';
  }

  private readStoredSession(): AuthResponse | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as AuthResponse) : null;
    } catch {
      return null;
    }
  }
}
