/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: categories.component.ts - Category CRUD listing & modal view surfacing HTTP 409 uniqueness errors (TSK-104)
 */
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { InventoryApiService } from '../../core/inventory-api.service';
import { Category } from '../../models/category.model';
import { formatHttpError } from '../../models/api-error.model';

@Component({
  selector: 'app-categories',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './categories.component.html',
  styleUrl: './categories.component.css'
})
export class CategoriesComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly api = inject(InventoryApiService);
  private readonly fb = inject(FormBuilder);

  readonly categories = signal<Category[]>([]);
  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  readonly modalOpen = signal(false);
  readonly editingCategoryId = signal<number | null>(null);

  readonly categoryForm = this.fb.nonNullable.group({
    categoryName: ['', [Validators.required, Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(2000)]]
  });

  ngOnInit(): void {
    this.loadCategories();
  }

  loadCategories(): void {
    this.api.listCategories().subscribe({
      next: (items) => this.categories.set(items),
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }

  openCreateModal(): void {
    this.editingCategoryId.set(null);
    this.errorBanner.set(null);
    this.categoryForm.reset({ categoryName: '', description: '' });
    this.modalOpen.set(true);
  }

  openEditModal(category: Category): void {
    this.editingCategoryId.set(category.id);
    this.errorBanner.set(null);
    this.categoryForm.reset({
      categoryName: category.categoryName,
      description: category.description ?? ''
    });
    this.modalOpen.set(true);
  }

  closeModal(): void {
    this.modalOpen.set(false);
  }

  saveCategory(): void {
    if (this.categoryForm.invalid) {
      this.categoryForm.markAllAsTouched();
      return;
    }

    const raw = this.categoryForm.getRawValue();
    const payload = {
      categoryName: raw.categoryName,
      description: raw.description.trim().length > 0 ? raw.description : null
    };
    const editId = this.editingCategoryId();
    this.errorBanner.set(null);

    if (editId === null) {
      this.api.createCategory(payload).subscribe({
        next: (created) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Created Category '${created.categoryName}'.`);
          this.loadCategories();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    } else {
      this.api.updateCategory(editId, payload).subscribe({
        next: (updated) => {
          this.modalOpen.set(false);
          this.successBanner.set(`Updated Category '${updated.categoryName}'.`);
          this.loadCategories();
        },
        error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
      });
    }
  }

  removeCategory(category: Category): void {
    this.errorBanner.set(null);
    this.api.deleteCategory(category.id).subscribe({
      next: () => {
        this.successBanner.set(`Deleted Category '${category.categoryName}'.`);
        this.loadCategories();
      },
      error: (err: unknown) => this.errorBanner.set(formatHttpError(err))
    });
  }
}
