/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: suppliers.component.ts - Supplier vendor directory CRUD, inline validation, and M:N part sourcing (US-10, US-11)
 */
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { formatHttpError } from '../../models/api-error.model';
import { SparePart } from '../../models/spare-part.model';
import { Supplier } from '../../models/supplier.model';

const RFC_EMAIL_REGEX = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const PHONE_REGEX = /^\+?[0-9][0-9\s()\-]{6,24}$/;

@Component({
  selector: 'app-suppliers',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule, CurrencyPipe],
  templateUrl: './suppliers.component.html',
  styleUrl: './suppliers.component.css'
})
export class SuppliersComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);

  readonly suppliers = signal<Supplier[]>([]);
  readonly allSpareParts = signal<SparePart[]>([]);
  readonly suppliedParts = signal<SparePart[]>([]);

  readonly searchQuery = signal('');
  readonly selectedSupplierId = signal<number | null>(null);
  readonly selectedPartToLink = signal<number>(0);

  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);
  readonly editingSupplierId = signal<number | null>(null);

  readonly supplierForm = this.fb.nonNullable.group({
    companyName: ['', [Validators.required, Validators.maxLength(150)]],
    phoneNumber: ['', [Validators.required, Validators.pattern(PHONE_REGEX)]],
    email: ['', [Validators.required, Validators.pattern(RFC_EMAIL_REGEX), Validators.maxLength(160)]],
    address: ['', [Validators.required, Validators.maxLength(300)]]
  });

  ngOnInit(): void {
    this.loadSuppliers();
    this.loadAllSpareParts();
  }

  loadSuppliers(): void {
    this.api.listSuppliers(this.searchQuery()).subscribe({
      next: (list) => {
        this.suppliers.set(list);
        const current = this.selectedSupplierId();
        if (current !== null && list.some((s) => s.id === current)) {
          this.loadSuppliedParts(current);
        } else if (list.length > 0 && current === null) {
          this.selectSupplier(list[0].id);
        } else if (list.length === 0) {
          this.selectedSupplierId.set(null);
          this.suppliedParts.set([]);
        }
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  loadAllSpareParts(): void {
    this.api.searchSpareParts().subscribe({
      next: (parts) => {
        this.allSpareParts.set(parts);
        if (parts.length > 0 && this.selectedPartToLink() === 0) {
          this.selectedPartToLink.set(parts[0].id);
        }
      }
    });
  }

  onSearchChange(q: string): void {
    this.searchQuery.set(q);
    this.loadSuppliers();
  }

  clearSearch(): void {
    this.searchQuery.set('');
    this.loadSuppliers();
  }

  selectSupplier(supplierId: number | string): void {
    const id = Number(supplierId);
    if (!id || Number.isNaN(id)) {
      this.selectedSupplierId.set(null);
      this.suppliedParts.set([]);
      return;
    }
    this.selectedSupplierId.set(id);
    this.loadSuppliedParts(id);
  }

  loadSuppliedParts(supplierId: number): void {
    this.api.listPartsForSupplier(supplierId).subscribe({
      next: (parts) => this.suppliedParts.set(parts),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  selectedSupplierName(): string {
    const id = this.selectedSupplierId();
    return this.suppliers().find((s) => s.id === id)?.companyName ?? 'Selected Supplier';
  }

  openCreateModal(): void {
    this.editingSupplierId.set(null);
    this.errorBanner.set(null);
    this.supplierForm.reset({
      companyName: '',
      phoneNumber: '',
      email: '',
      address: ''
    });
    this.modalOpen.set(true);
  }

  openEditModal(supplier: Supplier): void {
    this.editingSupplierId.set(supplier.id);
    this.errorBanner.set(null);
    this.supplierForm.reset({
      companyName: supplier.companyName,
      phoneNumber: supplier.phoneNumber,
      email: supplier.email,
      address: supplier.address
    });
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  saveSupplier(): void {
    if (this.supplierForm.invalid) {
      this.supplierForm.markAllAsTouched();
      return;
    }

    const payload = this.supplierForm.getRawValue();
    const editId = this.editingSupplierId();
    this.errorBanner.set(null);

    if (editId === null) {
      this.api.createSupplier(payload).subscribe({
        next: (created) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Added Supplier '${created.companyName}'.`);
          this.selectedSupplierId.set(created.id);
          this.loadSuppliers();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    } else {
      this.api.updateSupplier(editId, payload).subscribe({
        next: (updated) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Updated Supplier '${updated.companyName}'.`);
          this.loadSuppliers();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    }
  }

  removeSupplier(supplier: Supplier): void {
    this.errorBanner.set(null);
    this.api.deleteSupplier(supplier.id).subscribe({
      next: () => {
        this.successBanner.set(`Deleted Supplier '${supplier.companyName}'.`);
        if (this.selectedSupplierId() === supplier.id) {
          this.selectedSupplierId.set(null);
        }
        this.loadSuppliers();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  linkPartToSelectedSupplier(): void {
    const supplierId = this.selectedSupplierId();
    const partId = Number(this.selectedPartToLink());
    if (!supplierId || !partId) {
      return;
    }
    this.errorBanner.set(null);
    this.api.linkSupplierToPart(partId, supplierId).subscribe({
      next: () => {
        this.successBanner.set(`Associated SparePart with Supplier '${this.selectedSupplierName()}'.`);
        this.loadSuppliers();
        this.loadSuppliedParts(supplierId);
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  unlinkPartFromSelectedSupplier(part: SparePart): void {
    const supplierId = this.selectedSupplierId();
    if (!supplierId) {
      return;
    }
    this.errorBanner.set(null);
    this.api.unlinkSupplierFromPart(part.id, supplierId).subscribe({
      next: () => {
        this.successBanner.set(
          `Unlinked SparePart '${part.partNumber}' from Supplier '${this.selectedSupplierName()}'.`
        );
        this.loadSuppliers();
        this.loadSuppliedParts(supplierId);
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }
}
