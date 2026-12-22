/**
 * FILE ROLE: Component unit tests for ProductsPage (load, edit with version, inline delete).
 */
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { ProductApi } from './product-api';
import { Product } from './product.models';
import { ProductsPage } from './products-page';

describe('ProductsPage', () => {
  const sample: Product = {
    id: 1,
    name: 'Notebook',
    description: 'Grid',
    price: 12.5,
    ownerId: 'u1',
    ownerName: 'Ada',
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    version: 3,
    editable: true,
  };

  let apiMock: {
    list: ReturnType<typeof vi.fn>;
    summary: ReturnType<typeof vi.fn>;
    create: ReturnType<typeof vi.fn>;
    update: ReturnType<typeof vi.fn>;
    delete: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    apiMock = {
      list: vi.fn(() => of({ content: [sample], page: 0, size: 10, totalElements: 1, totalPages: 1 })),
      summary: vi.fn(() =>
        of({
          owner: { id: 'u1', email: 'ada@example.com', fullName: 'Ada', role: 'USER' },
          profileFromAuthService: true,
          myProductCount: 1,
          myInventoryValue: 12.5,
          totalProducts: 1,
        }),
      ),
      create: vi.fn(() => of(sample)),
      update: vi.fn(() => of(sample)),
      delete: vi.fn(() => of(undefined)),
    };

    await TestBed.configureTestingModule({
      imports: [ProductsPage],
      providers: [{ provide: ProductApi, useValue: apiMock }],
    }).compileComponents();
  });

  it('loads products and summary on init and sends version when updating', () => {
    const fixture = TestBed.createComponent(ProductsPage);
    const component = fixture.componentInstance as unknown as {
      startEdit: (p: Product) => void;
      save: () => void;
    };

    expect(apiMock.list).toHaveBeenCalledTimes(1);
    expect(apiMock.summary).toHaveBeenCalledTimes(1);

    component.startEdit(sample);
    component.save();

    expect(apiMock.update).toHaveBeenCalledWith(1, {
      name: 'Notebook',
      description: 'Grid',
      price: 12.5,
      version: 3,
    });
  });

  it('supports inline delete confirmation without window.confirm', () => {
    const fixture = TestBed.createComponent(ProductsPage);
    const component = fixture.componentInstance as unknown as {
      requestDelete: (p: Product) => void;
      cancelDelete: () => void;
      remove: (p: Product) => void;
      confirmingDeleteId: () => number | null;
    };

    component.requestDelete(sample);
    expect(component.confirmingDeleteId()).toBe(1);
    component.cancelDelete();
    expect(component.confirmingDeleteId()).toBeNull();

    component.requestDelete(sample);
    component.remove(sample);
    expect(apiMock.delete).toHaveBeenCalledWith(1);
    expect(component.confirmingDeleteId()).toBeNull();
  });
});
