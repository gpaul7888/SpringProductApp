/**
 * FILE ROLE: Typed HTTP wrapper for product-service endpoints (/api/products/**).
 * WHY IT EXISTS: Keeps URLs, query parameters, and response types out of UI components.
 *
 * DATA FLOW:
 *   products-page.ts -> ProductApi -> core/auth/auth.interceptor.ts (adds Bearer JWT)
 *   -> proxy.conf.json -> api-gateway (:8090) -> product-service ProductController
 *   -> PostgreSQL product_db (and auth-service /api/users/me for summary()).
 *
 * CONNECTIONS: Uses product.models.ts; injected by products-page.ts.
 *
 * CRUD DATA FLOW (step 3):
 * - PREVIOUS FILE: products-page.ts (with product.models.ts)
 * - NEXT FILE:     core/auth/auth.interceptor.ts (via HttpClient registered in app.config.ts)
 * - RETURN FLOW:   Observable response -> products-page.ts (errors -> core/http/problem.ts)
 */
import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Page, Product, ProductRequest, ProductSummary } from './product.models';

/** Thin typed wrapper around product-service (reached through the gateway at /api/products). */
@Injectable({ providedIn: 'root' })
export class ProductApi {
  private readonly http = inject(HttpClient);
  // Base path proxied to api-gateway (:8090) -> product-service (:8081).
  private readonly baseUrl = '/api/products';

  // READ (list): GET /api/products?page=&size=&sort=name,asc[&q=]
  list(query: string, page: number, size: number): Observable<Page<Product>> {
    let params = new HttpParams().set('page', page).set('size', size).set('sort', 'name,asc');
    // Omit ?q= when search input is empty/whitespace.
    if (query.trim()) {
      params = params.set('q', query.trim());
    }
    return this.http.get<Page<Product>>(this.baseUrl, { params });
  }

  // READ (dashboard): GET /api/products/summary (combines product_db + auth-service profile).
  summary(): Observable<ProductSummary> {
    return this.http.get<ProductSummary>(`${this.baseUrl}/summary`);
  }

  // CREATE: POST /api/products with JSON ProductRequest body.
  create(request: ProductRequest): Observable<Product> {
    return this.http.post<Product>(this.baseUrl, request);
  }

  // UPDATE: PUT /api/products/{id} with JSON ProductRequest body.
  update(id: number, request: ProductRequest): Observable<Product> {
    return this.http.put<Product>(`${this.baseUrl}/${id}`, request);
  }

  // DELETE: DELETE /api/products/{id} (returns HTTP 204 empty body).
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
