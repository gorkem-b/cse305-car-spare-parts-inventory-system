/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: spare-parts.component.ts - Master SparePart catalog, live search, and HTTP 422 capacity modal (TSK-108a)
 */
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { Category } from '../../models/category.model';
import { Shelf } from '../../models/shelf.model';
import { SparePart } from '../../models/spare-part.model';
import { formatHttpError } from '../../models/api-error.model';

@Component({
  selector: 'app-spare-parts',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule, CurrencyPipe],
  templateUrl: './spare-parts.component.html',
  styleUrl: './spare-parts.component.css'
})
export class SparePartsComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);

  readonly spareParts = signal<SparePart[]>([]);
  readonly categories = signal<Category[]>([]);
  readonly shelves = signal<Shelf[]>([]);

  readonly searchQuery = signal('');
  readonly selectedCategoryFilter = signal<string>('');

  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);
  readonly editingPartId = signal<number | null>(null);

  readonly partForm = this.fb.nonNullable.group({
    partNumber: ['', [Validators.required, Validators.maxLength(80)]],
    name: ['', [Validators.required, Validators.maxLength(150)]],
    brand: ['', [Validators.required, Validators.maxLength(100)]],
    unitPrice: [0, [Validators.required, Validators.min(0)]],
    stockQuantity: [1, [Validators.required, Validators.min(0)]],
    minimumStockLevel: [5, [Validators.required, Validators.min(0)]],
    categoryId: [0, [Validators.required, Validators.min(1)]],
    shelfId: [0, [Validators.required, Validators.min(1)]]
  });

  ngOnInit(): void {
    this.loadReferenceData();
    this.loadCatalog();
  }

  loadReferenceData(): void {
    this.api.listCategories().subscribe({
      next: (cats) => this.categories.set(cats)
    });
    this.api.listShelves().subscribe({
      next: (sh) => this.shelves.set(sh)
    });
  }

  loadCatalog(): void {
    const catParam = this.selectedCategoryFilter() ? Number(this.selectedCategoryFilter()) : null;
    this.api.searchSpareParts(this.searchQuery(), catParam).subscribe({
      next: (parts) => this.spareParts.set(parts),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  onSearchChange(query: string): void {
    this.searchQuery.set(query);
    this.loadCatalog();
  }

  onCategoryFilterChange(catId: string): void {
    this.selectedCategoryFilter.set(catId);
    this.loadCatalog();
  }

  resetFilters(): void {
    this.searchQuery.set('');
    this.selectedCategoryFilter.set('');
    this.loadCatalog();
  }

  openCreateModal(): void {
    this.loadReferenceData();
    this.editingPartId.set(null);
    this.errorBanner.set(null);
    const defaultCategory = this.categories()[0]?.id ?? 0;
    const defaultShelf = this.shelves()[0]?.id ?? 0;
    this.partForm.reset({
      partNumber: '',
      name: '',
      brand: '',
      unitPrice: 0,
      stockQuantity: 1,
      minimumStockLevel: 5,
      categoryId: defaultCategory,
      shelfId: defaultShelf
    });
    this.modalOpen.set(true);
  }

  openEditModal(part: SparePart): void {
    this.loadReferenceData();
    this.editingPartId.set(part.id);
    this.errorBanner.set(null);
    this.partForm.reset({
      partNumber: part.partNumber,
      name: part.name,
      brand: part.brand,
      unitPrice: part.unitPrice,
      stockQuantity: part.stockQuantity,
      minimumStockLevel: part.minimumStockLevel,
      categoryId: part.categoryId,
      shelfId: part.shelfId
    });
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  saveSparePart(): void {
    if (this.partForm.invalid) {
      this.partForm.markAllAsTouched();
      return;
    }

    const raw = this.partForm.getRawValue();
    const payload = {
      partNumber: raw.partNumber,
      name: raw.name,
      brand: raw.brand,
      unitPrice: Number(raw.unitPrice),
      stockQuantity: Number(raw.stockQuantity),
      minimumStockLevel: Number(raw.minimumStockLevel),
      categoryId: Number(raw.categoryId),
      shelfId: Number(raw.shelfId)
    };
    const editId = this.editingPartId();
    this.errorBanner.set(null);

    if (editId === null) {
      this.api.createSparePart(payload).subscribe({
        next: (created) => {
          this.modalOpen.set(false);
          this.successBanner.set(
            `Registered SparePart '${created.partNumber}' on Shelf '${created.shelfCode}'.`
          );
          this.loadCatalog();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    } else {
      this.api.updateSparePart(editId, payload).subscribe({
        next: (updated) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Updated SparePart '${updated.partNumber}'.`);
          this.loadCatalog();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    }
  }

  removeSparePart(part: SparePart): void {
    this.errorBanner.set(null);
    this.api.deleteSparePart(part.id).subscribe({
      next: () => {
        this.successBanner.set(`Deleted SparePart '${part.partNumber}'.`);
        this.loadCatalog();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }
}
