/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: stock-transactions.component.ts - Inbound/Outbound recording form with live balance preview & audit log (US-05, US-07)
 */
import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { SparePart } from '../../models/spare-part.model';
import {
  StockTransaction,
  StockTransactionFilter,
  TransactionType
} from '../../models/stock-transaction.model';
import { formatHttpError } from '../../models/api-error.model';

@Component({
  selector: 'app-stock-transactions',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule, DatePipe],
  templateUrl: './stock-transactions.component.html',
  styleUrl: './stock-transactions.component.css'
})
export class StockTransactionsComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);

  readonly parts = signal<SparePart[]>([]);
  readonly transactions = signal<StockTransaction[]>([]);

  // Audit filter signals (TSK-206)
  readonly filterStartDate = signal('');
  readonly filterEndDate = signal('');
  readonly filterPartNumber = signal('');
  readonly filterEmployeeNumber = signal('');
  readonly filterType = signal('');

  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);

  // Reactive live preview signals for INBOUND/OUTBOUND form (TSK-202a)
  readonly selectedPartId = signal<number>(0);
  readonly selectedType = signal<TransactionType>('INBOUND');
  readonly selectedQty = signal<number>(1);

  readonly selectedPart = computed<SparePart | null>(() => {
    const id = this.selectedPartId();
    return this.parts().find((p) => p.id === id) ?? null;
  });

  readonly projectedStock = computed<number | null>(() => {
    const part = this.selectedPart();
    if (!part) return null;
    const qty = Number(this.selectedQty()) || 0;
    return this.selectedType() === 'INBOUND'
      ? part.stockQuantity + qty
      : part.stockQuantity - qty;
  });

  readonly willCauseNegativeStock = computed<boolean>(() => {
    const proj = this.projectedStock();
    return proj !== null && proj < 0;
  });

  readonly willDropBelowMin = computed<boolean>(() => {
    const part = this.selectedPart();
    const proj = this.projectedStock();
    return part !== null && proj !== null && proj >= 0 && proj <= part.minimumStockLevel;
  });

  readonly txForm = this.fb.nonNullable.group({
    transactionNumber: ['', [Validators.maxLength(60)]],
    transactionType: ['INBOUND' as TransactionType, [Validators.required]],
    sparePartId: [0, [Validators.required, Validators.min(1)]],
    quantity: [1, [Validators.required, Validators.min(1)]]
  });

  ngOnInit(): void {
    this.loadParts(() => {
      const replenishId = Number(this.route.snapshot.queryParamMap.get('replenishPartId'));
      if (replenishId > 0 && this.authService.canRecordStockTransaction()) {
        this.openRecordModal(replenishId, 'INBOUND');
      }
    });
    this.loadTransactions();

    this.txForm.controls.sparePartId.valueChanges.subscribe((id) => this.selectedPartId.set(Number(id)));
    this.txForm.controls.transactionType.valueChanges.subscribe((t) => this.selectedType.set(t));
    this.txForm.controls.quantity.valueChanges.subscribe((q) => this.selectedQty.set(Number(q)));
  }

  loadParts(afterLoad?: () => void): void {
    this.api.searchSpareParts().subscribe({
      next: (items) => {
        this.parts.set(items);
        if (afterLoad) afterLoad();
      }
    });
  }

  buildFilter(): StockTransactionFilter {
    return {
      startDate: this.filterStartDate(),
      endDate: this.filterEndDate(),
      partNumber: this.filterPartNumber(),
      employeeNumber: this.authService.isClerkOwnTxScoped() ? '' : this.filterEmployeeNumber(),
      transactionType: this.filterType()
    };
  }

  loadTransactions(): void {
    this.errorBanner.set(null);
    this.api.listStockTransactions(this.buildFilter()).subscribe({
      next: (rows) => this.transactions.set(rows),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  resetFilters(): void {
    this.filterStartDate.set('');
    this.filterEndDate.set('');
    this.filterPartNumber.set('');
    this.filterEmployeeNumber.set('');
    this.filterType.set('');
    this.loadTransactions();
  }

  openRecordModal(preselectPartId?: number, type: TransactionType = 'INBOUND'): void {
    this.loadParts();
    this.errorBanner.set(null);
    const defaultPartId = preselectPartId ?? this.parts()[0]?.id ?? 0;
    this.txForm.reset({
      transactionNumber: '',
      transactionType: type,
      sparePartId: defaultPartId,
      quantity: 1
    });
    this.selectedPartId.set(defaultPartId);
    this.selectedType.set(type);
    this.selectedQty.set(1);
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  submitTransaction(): void {
    if (this.txForm.invalid) {
      this.txForm.markAllAsTouched();
      return;
    }

    const raw = this.txForm.getRawValue();
    this.errorBanner.set(null);

    this.api.recordStockTransaction({
      transactionNumber: raw.transactionNumber.trim().length > 0 ? raw.transactionNumber.trim() : null,
      transactionType: raw.transactionType,
      sparePartId: Number(raw.sparePartId),
      quantity: Number(raw.quantity)
    }).subscribe({
      next: (created) => {
        this.modalOpen.set(false);
        this.successBanner.set(
          `Recorded ${created.transactionType} (${created.transactionNumber}) for ${created.partNumber}: `
          + `qty ${created.quantity}. New stock balance: ${created.currentPartStockQuantity}.`
        );
        this.loadParts();
        this.loadTransactions();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  exportCsv(): void {
    this.errorBanner.set(null);
    this.api.exportAuditCsv(this.buildFilter()).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = 'stock_transactions_audit.csv';
        anchor.click();
        window.URL.revokeObjectURL(url);
        this.successBanner.set('Exported filtered audit report to stock_transactions_audit.csv.');
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }
}
