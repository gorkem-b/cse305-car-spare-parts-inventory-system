/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: staff.component.ts - Self-profile view (all roles) and WarehouseStaff CRUD UI (Manager only, TSK-102)
 */
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { ALL_ROLES, ROLE_LABELS, Role, WarehouseStaff } from '../../models/staff.model';
import { formatHttpError } from '../../models/api-error.model';

@Component({
  selector: 'app-staff',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './staff.component.html',
  styleUrl: './staff.component.css'
})
export class StaffComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);

  readonly roles: Role[] = ALL_ROLES;
  readonly roleLabels = ROLE_LABELS;

  readonly myProfile = signal<WarehouseStaff | null>(null);
  readonly staffList = signal<WarehouseStaff[]>([]);
  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);
  readonly editingStaffId = signal<number | null>(null);

  readonly staffForm = this.fb.nonNullable.group({
    employeeNumber: ['', [Validators.required, Validators.maxLength(50)]],
    fullName: ['', [Validators.required, Validators.maxLength(150)]],
    role: ['WAREHOUSE_CLERK' as Role, [Validators.required]],
    password: ['']
  });

  ngOnInit(): void {
    this.loadSelfProfile();
    if (this.authService.isWarehouseManager()) {
      this.loadStaffDirectory();
    }
  }

  loadSelfProfile(): void {
    this.api.getMyProfile().subscribe({
      next: (profile) => this.myProfile.set(profile),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  loadStaffDirectory(): void {
    this.api.listStaff().subscribe({
      next: (items) => this.staffList.set(items),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  openCreateModal(): void {
    this.editingStaffId.set(null);
    this.errorBanner.set(null);
    this.staffForm.reset({
      employeeNumber: '',
      fullName: '',
      role: 'WAREHOUSE_CLERK',
      password: ''
    });
    this.staffForm.controls.password.setValidators([Validators.required, Validators.minLength(6)]);
    this.staffForm.controls.password.updateValueAndValidity();
    this.modalOpen.set(true);
  }

  openEditModal(staff: WarehouseStaff): void {
    this.editingStaffId.set(staff.id);
    this.errorBanner.set(null);
    this.staffForm.reset({
      employeeNumber: staff.employeeNumber,
      fullName: staff.fullName,
      role: staff.role,
      password: ''
    });
    this.staffForm.controls.password.clearValidators();
    this.staffForm.controls.password.updateValueAndValidity();
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  saveStaff(): void {
    if (this.staffForm.invalid) {
      this.staffForm.markAllAsTouched();
      return;
    }

    const raw = this.staffForm.getRawValue();
    const editId = this.editingStaffId();
    this.errorBanner.set(null);

    if (editId === null) {
      this.api.createStaff({
        employeeNumber: raw.employeeNumber,
        fullName: raw.fullName,
        role: raw.role,
        password: raw.password
      }).subscribe({
        next: (created) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Registered staff member ${created.employeeNumber} (${ROLE_LABELS[created.role]}).`);
          this.loadStaffDirectory();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    } else {
      this.api.updateStaff(editId, {
        employeeNumber: raw.employeeNumber,
        fullName: raw.fullName,
        role: raw.role,
        password: raw.password.trim().length > 0 ? raw.password : null
      }).subscribe({
        next: (updated) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Updated staff member ${updated.employeeNumber}.`);
          this.loadSelfProfile();
          this.loadStaffDirectory();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    }
  }

  removeStaff(staff: WarehouseStaff): void {
    this.errorBanner.set(null);
    this.api.deleteStaff(staff.id).subscribe({
      next: () => {
        this.successBanner.set(`Deleted staff member ${staff.employeeNumber}.`);
        this.loadStaffDirectory();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }
}
