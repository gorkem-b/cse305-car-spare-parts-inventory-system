/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: vehicles.component.ts - VehicleModel catalog CRUD and M:N SparePart fitment locator UI (US-08, US-09)
 */
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { formatHttpError } from '../../models/api-error.model';
import { SparePart } from '../../models/spare-part.model';
import { VehicleModel } from '../../models/vehicle-model.model';

@Component({
  selector: 'app-vehicles',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule, CurrencyPipe],
  templateUrl: './vehicles.component.html',
  styleUrl: './vehicles.component.css'
})
export class VehiclesComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);

  readonly vehicles = signal<VehicleModel[]>([]);
  readonly allSpareParts = signal<SparePart[]>([]);
  readonly compatibleParts = signal<SparePart[]>([]);

  readonly searchQuery = signal('');
  readonly selectedVehicleId = signal<number | null>(null);
  readonly selectedPartToLink = signal<number>(0);

  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);
  readonly editingVehicleId = signal<number | null>(null);

  readonly vehicleForm = this.fb.nonNullable.group({
    make: ['', [Validators.required, Validators.maxLength(100)]],
    modelName: ['', [Validators.required, Validators.maxLength(120)]],
    productionYear: [2022, [Validators.required, Validators.min(1950), Validators.max(2100)]]
  });

  ngOnInit(): void {
    this.loadVehicles();
    this.loadAllSpareParts();
  }

  loadVehicles(): void {
    this.api.listVehicleModels(this.searchQuery()).subscribe({
      next: (list) => {
        this.vehicles.set(list);
        const currentSelected = this.selectedVehicleId();
        if (currentSelected !== null && list.some((v) => v.id === currentSelected)) {
          this.loadCompatibleParts(currentSelected);
        } else if (list.length > 0 && currentSelected === null) {
          this.selectVehicleForFitment(list[0].id);
        } else if (list.length === 0) {
          this.selectedVehicleId.set(null);
          this.compatibleParts.set([]);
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

  onSearchChange(query: string): void {
    this.searchQuery.set(query);
    this.loadVehicles();
  }

  clearSearch(): void {
    this.searchQuery.set('');
    this.loadVehicles();
  }

  selectVehicleForFitment(vehicleId: number | string): void {
    const id = Number(vehicleId);
    if (!id || Number.isNaN(id)) {
      this.selectedVehicleId.set(null);
      this.compatibleParts.set([]);
      return;
    }
    this.selectedVehicleId.set(id);
    this.loadCompatibleParts(id);
  }

  loadCompatibleParts(vehicleId: number): void {
    this.api.listCompatiblePartsForVehicle(vehicleId).subscribe({
      next: (parts) => this.compatibleParts.set(parts),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  selectedVehicleLabel(): string {
    const id = this.selectedVehicleId();
    const match = this.vehicles().find((v) => v.id === id);
    return match ? `${match.make} ${match.modelName} (${match.productionYear})` : 'None selected';
  }

  openCreateModal(): void {
    this.editingVehicleId.set(null);
    this.errorBanner.set(null);
    this.vehicleForm.reset({ make: '', modelName: '', productionYear: 2022 });
    this.modalOpen.set(true);
  }

  openEditModal(vehicle: VehicleModel): void {
    this.editingVehicleId.set(vehicle.id);
    this.errorBanner.set(null);
    this.vehicleForm.reset({
      make: vehicle.make,
      modelName: vehicle.modelName,
      productionYear: vehicle.productionYear
    });
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  saveVehicle(): void {
    if (this.vehicleForm.invalid) {
      this.vehicleForm.markAllAsTouched();
      return;
    }

    const raw = this.vehicleForm.getRawValue();
    const payload = {
      make: raw.make,
      modelName: raw.modelName,
      productionYear: Number(raw.productionYear)
    };
    const editId = this.editingVehicleId();
    this.errorBanner.set(null);

    if (editId === null) {
      this.api.createVehicleModel(payload).subscribe({
        next: (created) => {
          this.modalOpen.set(false);
          this.successBanner.set(
            `Registered VehicleModel '${created.make} ${created.modelName} (${created.productionYear})'.`
          );
          this.selectedVehicleId.set(created.id);
          this.loadVehicles();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    } else {
      this.api.updateVehicleModel(editId, payload).subscribe({
        next: (updated) => {
          this.modalOpen.set(false);
          this.successBanner.set(
            `Updated VehicleModel '${updated.make} ${updated.modelName} (${updated.productionYear})'.`
          );
          this.loadVehicles();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    }
  }

  removeVehicle(vehicle: VehicleModel): void {
    this.errorBanner.set(null);
    this.api.deleteVehicleModel(vehicle.id).subscribe({
      next: () => {
        this.successBanner.set(
          `Deleted VehicleModel '${vehicle.make} ${vehicle.modelName} (${vehicle.productionYear})'.`
        );
        if (this.selectedVehicleId() === vehicle.id) {
          this.selectedVehicleId.set(null);
        }
        this.loadVehicles();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  linkSelectedPart(): void {
    const vehicleId = this.selectedVehicleId();
    const partId = Number(this.selectedPartToLink());
    if (!vehicleId || !partId) {
      return;
    }
    this.errorBanner.set(null);
    this.api.linkPartToVehicle(partId, vehicleId).subscribe({
      next: () => {
        this.successBanner.set(`Linked compatible SparePart to ${this.selectedVehicleLabel()}.`);
        this.loadVehicles();
        this.loadCompatibleParts(vehicleId);
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  unlinkPart(part: SparePart): void {
    const vehicleId = this.selectedVehicleId();
    if (!vehicleId) {
      return;
    }
    this.errorBanner.set(null);
    this.api.unlinkPartFromVehicle(part.id, vehicleId).subscribe({
      next: () => {
        this.successBanner.set(
          `Removed compatibility link between '${part.partNumber}' and ${this.selectedVehicleLabel()}.`
        );
        this.loadVehicles();
        this.loadCompatibleParts(vehicleId);
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }
}
