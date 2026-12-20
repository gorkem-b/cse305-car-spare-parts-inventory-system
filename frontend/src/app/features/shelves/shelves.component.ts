/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: shelves.component.ts - Physical Shelf setup, aisleNumber filtering, and HTTP 400 validation UI (TSK-106)
 */
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { Shelf } from '../../models/shelf.model';
import { formatHttpError } from '../../models/api-error.model';

@Component({
  selector: 'app-shelves',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule],
  templateUrl: './shelves.component.html',
  styleUrl: './shelves.component.css'
})
export class ShelvesComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);

  readonly shelves = signal<Shelf[]>([]);
  readonly knownAisles = signal<string[]>([]);
  readonly aisleFilter = signal('');
  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);
  readonly editingShelfId = signal<number | null>(null);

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
}
