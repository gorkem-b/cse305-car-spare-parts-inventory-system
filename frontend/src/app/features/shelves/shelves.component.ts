/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: shelves.component.ts - Physical Shelf setup, aisle filter, occupancy %, and US-12 part relocation UI
 */
import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { formatHttpError } from '../../models/api-error.model';
import { Shelf } from '../../models/shelf.model';
import { SparePart } from '../../models/spare-part.model';

@Component({
  selector: 'app-shelves',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule, DecimalPipe],
  templateUrl: './shelves.component.html',
  styleUrl: './shelves.component.css'
})
export class ShelvesComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);

  readonly shelves = signal<Shelf[]>([]);
  readonly allShelves = signal<Shelf[]>([]);
  readonly allSpareParts = signal<SparePart[]>([]);
  readonly knownAisles = signal<string[]>([]);
  readonly aisleFilter = signal('');
  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);
  readonly editingShelfId = signal<number | null>(null);

  readonly relocateModalOpen = signal(false);
  readonly selectedRelocatePartId = signal<number>(0);
  readonly selectedTargetShelfId = signal<number>(0);

  readonly shelfForm = this.fb.nonNullable.group({
    shelfCode: ['', [Validators.required, Validators.maxLength(50)]],
    aisleNumber: ['', [Validators.required, Validators.maxLength(50)]],
    capacity: [50, [Validators.required, Validators.min(1)]]
  });

  ngOnInit(): void {
    this.refreshAisleOptions();
    this.loadShelves();
  }

  refreshAisleOptions(): void {
    this.api.listShelves().subscribe({
      next: (all) => {
        this.allShelves.set(all);
        const distinct = Array.from(new Set(all.map((s) => s.aisleNumber))).sort();
        this.knownAisles.set(distinct);
      }
    });
  }

  loadShelves(): void {
    this.api.listShelves(this.aisleFilter()).subscribe({
      next: (items) => this.shelves.set(items),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  applyAisleFilter(value: string): void {
    this.aisleFilter.set(value);
    this.loadShelves();
  }

  clearFilter(): void {
    this.aisleFilter.set('');
    this.loadShelves();
  }

  openCreateModal(): void {
    this.editingShelfId.set(null);
    this.errorBanner.set(null);
    this.shelfForm.reset({ shelfCode: '', aisleNumber: '', capacity: 50 });
    this.modalOpen.set(true);
  }

  openEditModal(shelf: Shelf): void {
    this.editingShelfId.set(shelf.id);
    this.errorBanner.set(null);
    this.shelfForm.reset({
      shelfCode: shelf.shelfCode,
      aisleNumber: shelf.aisleNumber,
      capacity: shelf.capacity
    });
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  saveShelf(): void {
    if (this.shelfForm.controls.shelfCode.invalid || this.shelfForm.controls.aisleNumber.invalid) {
      this.shelfForm.markAllAsTouched();
      return;
    }

    const raw = this.shelfForm.getRawValue();
    const editId = this.editingShelfId();
    this.errorBanner.set(null);

    if (editId === null) {
      this.api.createShelf(raw).subscribe({
        next: (created) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Configured Shelf '${created.shelfCode}' in '${created.aisleNumber}'.`);
          this.refreshAisleOptions();
          this.loadShelves();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    } else {
      this.api.updateShelf(editId, raw).subscribe({
        next: (updated) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Updated Shelf '${updated.shelfCode}'.`);
          this.refreshAisleOptions();
          this.loadShelves();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    }
  }

  removeShelf(shelf: Shelf): void {
    this.errorBanner.set(null);
    this.api.deleteShelf(shelf.id).subscribe({
      next: () => {
        this.successBanner.set(`Deleted Shelf '${shelf.shelfCode}'.`);
        this.refreshAisleOptions();
        this.loadShelves();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  openRelocateModal(): void {
    this.errorBanner.set(null);
    this.refreshAisleOptions();
    this.api.searchSpareParts().subscribe({
      next: (parts) => {
        this.allSpareParts.set(parts);
        const firstPart = parts[0];
        this.selectedRelocatePartId.set(firstPart?.id ?? 0);
        const candidateShelf = this.allShelves().find((s) => s.id !== firstPart?.shelfId) ?? this.allShelves()[0];
        this.selectedTargetShelfId.set(candidateShelf?.id ?? 0);
        this.relocateModalOpen.set(true);
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  closeRelocateModal(): void {
    this.relocateModalOpen.set(false);
  }

  selectedPartForRelocation(): SparePart | undefined {
    return this.allSpareParts().find((p) => p.id === Number(this.selectedRelocatePartId()));
  }

  selectedDestinationShelf(): Shelf | undefined {
    return this.allShelves().find((s) => s.id === Number(this.selectedTargetShelfId()));
  }

  confirmRelocation(): void {
    const partId = Number(this.selectedRelocatePartId());
    const targetShelfId = Number(this.selectedTargetShelfId());
    if (!partId || !targetShelfId) {
      return;
    }
    this.errorBanner.set(null);
    this.api.relocateSparePart(partId, targetShelfId).subscribe({
      next: (res) => {
        this.relocateModalOpen.set(false);
        this.successBanner.set(
          `Relocated '${res.partNumber}' (${res.movedStockQuantity} units) from '${res.sourceShelfCode}' to '${res.targetShelfCode}' (${res.targetShelfOccupancyPercentage}% utilized).`
        );
        this.refreshAisleOptions();
        this.loadShelves();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }
}
