/**
 * FILE ROLE: Smart page component for /products (protected by authGuard).
 * WHY IT EXISTS: Orchestrates dashboard summary loading, paged search, create/edit
 * form state, delete confirmation, and refreshes after writes using Angular signals.
 *
 * DATA FLOW:
 * - On init: calls loadPage(0) + loadSummary() via ProductApi.
 * - On save/delete: ProductApi -> auth.interceptor.ts -> proxy.conf.json ->
 *   api-gateway -> product-service -> product_db -> then refreshes list & summary.
 * - On API error: core/http/problem.ts -> formError / listError signals.
 *
 * CONNECTIONS: Uses product-api.ts, product.models.ts, products-page.html/css,
 * and core/http/problem.ts. Lazy-loaded by app.routes.ts.
 *
 * CRUD DATA FLOW (step 2):
 * - PREVIOUS FILE: products-page.html (user event) or app.routes.ts (page init)
 * - NEXT FILE:     product-api.ts (list / summary / create / update / delete using product.models.ts)
 * - RETURN FLOW:   updates signals -> products-page.html (errors via core/http/problem.ts)
 */
import { CurrencyPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Subscription } from 'rxjs';
import { errorMessage } from '../../core/http/problem';
import { ProductApi } from './product-api';
import { Page, Product, ProductRequest, ProductSummary } from './product.models';

const PAGE_SIZE = 10;

@Component({
  selector: 'app-products-page',
  imports: [ReactiveFormsModule, CurrencyPipe],
  templateUrl: './products-page.html',
  styleUrl: './products-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProductsPage {
  private readonly api = inject(ProductApi);

  // List state
  protected readonly page = signal<Page<Product> | null>(null);
  protected readonly loading = signal(false);
  protected readonly listError = signal<string | null>(null);
  protected readonly search = new FormControl('', { nonNullable: true });
  private activeQuery = '';
  // Tracks the in-flight list request so rapid search/paging cancels stale responses.
  private listRequest?: Subscription;

  // Summary state (product-service combines its data with auth-service's)
  protected readonly summary = signal<ProductSummary | null>(null);

  // Inline delete confirmation state (avoids blocking window.confirm dialog).
  protected readonly confirmingDeleteId = signal<number | null>(null);

  // Form state - the same form is used to create and to edit
  protected readonly editing = signal<Product | null>(null);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly form = inject(NonNullableFormBuilder).group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    description: ['', Validators.maxLength(1000)],
    price: [null as number | null, [Validators.required, Validators.min(0.01), Validators.max(99_999_999.99)]],
  });

  // Fetch initial page 0 and dashboard summary when the page opens.
  constructor() {
    this.loadPage(0);
    this.loadSummary();
  }

  // Commit search text and jump back to page 0.
  protected applySearch(): void {
    this.activeQuery = this.search.value;
    this.loadPage(0);
  }

  // Request a specific zero-based page index from the backend.
  protected goToPage(index: number): void {
    this.loadPage(index);
  }

  // Switch shared form into edit mode and pre-populate existing product values.
  protected startEdit(product: Product): void {
    this.editing.set(product);
    this.formError.set(null);
    this.form.setValue({ name: product.name, description: product.description ?? '', price: product.price });
  }

  // Exit edit mode, clear errors, and reset form controls back to defaults.
  protected cancelEdit(): void {
    this.editing.set(null);
    this.formError.set(null);
    this.form.reset();
  }

  // Handles both CREATE (editing() === null) and UPDATE (editing() !== null).
  protected save(): void {
    // Reject invalid forms client-side and display inline validation hints.
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { name, description, price } = this.form.getRawValue();
    const editing = this.editing();
    // Convert empty string description to null and send version on edit for optimistic locking.
    const request: ProductRequest = {
      name,
      description: description || null,
      price: price as number,
      ...(editing ? { version: editing.version } : {}),
    };
    // Pick PUT for editing an existing row or POST for adding a new row.
    const call = editing ? this.api.update(editing.id, request) : this.api.create(request);

    this.saving.set(true);
    this.formError.set(null);
    call.subscribe({
      next: () => {
        this.saving.set(false);
        this.cancelEdit();
        this.refresh(); // the list now updates right after saving
      },
      error: (err: unknown) => {
        // Show RFC 9457 validation/403/409/network message inside the form card.
        this.formError.set(errorMessage(err));
        this.saving.set(false);
      },
    });
  }

  // Opens inline Confirm / Cancel controls for the selected product row.
  protected requestDelete(product: Product): void {
    this.confirmingDeleteId.set(product.id);
  }

  // Closes inline delete confirmation without calling the backend.
  protected cancelDelete(): void {
    this.confirmingDeleteId.set(null);
  }

  // Sends DELETE /api/products/{id} after inline confirmation.
  protected remove(product: Product): void {
    this.confirmingDeleteId.set(null);
    this.api.delete(product.id).subscribe({
      next: () => {
        // Clear editor if the user deleted the product currently loaded in the form.
        if (this.editing()?.id === product.id) {
          this.cancelEdit();
        }
        this.refresh();
      },
      error: (err: unknown) => this.listError.set(errorMessage(err)),
    });
  }

  // Reloads the current list page and dashboard summary totals together.
  private refresh(): void {
    this.loadPage(this.page()?.page ?? 0);
    this.loadSummary();
  }

  // Calls ProductApi.list(), cancelling any earlier in-flight call to avoid stale UI updates.
  private loadPage(index: number): void {
    this.listRequest?.unsubscribe();
    this.loading.set(true);
    this.listError.set(null);
    this.listRequest = this.api.list(this.activeQuery, index, PAGE_SIZE).subscribe({
      next: (page) => {
        // Deleting the last item on a page leaves it empty: step back one page.
        if (page.content.length === 0 && page.page > 0) {
          this.loadPage(page.page - 1);
          return;
        }
        this.page.set(page);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.listError.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  // Calls GET /api/products/summary; hides stat cards gracefully if it fails.
  private loadSummary(): void {
    this.api.summary().subscribe({
      next: (summary) => this.summary.set(summary),
      error: () => this.summary.set(null), // the summary is optional; the page still works without it
    });
  }
}
