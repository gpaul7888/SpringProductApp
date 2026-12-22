/**
 * FILE ROLE: TypeScript interfaces mirroring product-service Java DTO records.
 * WHY IT EXISTS: Aligns frontend shapes with ProductResponse, ProductRequest,
 * PageResponse, and ProductSummary for compile-time safety across the HTTP boundary.
 *
 * CONNECTIONS: Imported by product-api.ts and products-page.ts.
 *
 * CRUD DATA FLOW (product payload types):
 * - PREVIOUS FILE: products-page.ts (builds ProductRequest)
 * - NEXT FILE:     product-api.ts (mirrors product-service DTOs: ProductResponse, PageResponse, ProductSummary)
 */
/** Mirrors product-service's ProductResponse record. */
export interface Product {
  id: number;
  name: string;
  description: string | null;
  price: number;
  ownerId: string | null;
  ownerName: string | null;
  createdAt: string;
  updatedAt: string;
  version: number;
  editable: boolean;
}

export interface ProductRequest {
  name: string;
  description: string | null;
  price: number;
  version?: number | null;
}

/** Mirrors product-service's PageResponse record. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** Mirrors product-service's ProductSummary record. */
export interface ProductSummary {
  owner: { id: string; email: string | null; fullName: string; role: string | null };
  profileFromAuthService: boolean;
  myProductCount: number;
  myInventoryValue: number;
  totalProducts: number;
}
