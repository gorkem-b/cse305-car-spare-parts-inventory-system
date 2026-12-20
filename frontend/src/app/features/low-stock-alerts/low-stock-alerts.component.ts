/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
 * Author: Görkem Bozkaya - 251805044
 * File: low-stock-alerts.component.ts - Real-time Low-Stock Alert Watchlist view (US-06 / TSK-204)
 */
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { LowStockAlert } from '../../models/stock-transaction.model';
import { formatHttpError } from '../../models/api-error.model';

@Component({
  selector: 'app-low-stock-alerts',
  standalone: true,
  imports: [CurrencyPipe, RouterLink],
  templateUrl: './low-stock-alerts.component.html',
  styleUrl: './low-stock-alerts.component.css'
})
export class LowStockAlertsComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);

  readonly alerts = signal<LowStockAlert[]>([]);
  readonly errorBanner = signal<string | null>(null);

  readonly outOfStockCount = computed(
    () => this.alerts().filter((a) => a.severity === 'OUT_OF_STOCK').length
  );
  readonly criticalCount = computed(
    () => this.alerts().filter((a) => a.severity === 'CRITICAL').length
  );

  ngOnInit(): void {
    this.refreshWatchlist();
  }

  refreshWatchlist(): void {
    this.errorBanner.set(null);
    this.api.getLowStockAlerts().subscribe({
      next: (items) => this.alerts.set(items),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  severityLabel(severity: LowStockAlert['severity']): string {
    switch (severity) {
      case 'OUT_OF_STOCK':
        return 'OUT OF STOCK';
      case 'CRITICAL':
        return 'CRITICAL';
      default:
        return 'LOW STOCK';
    }
  }
}
