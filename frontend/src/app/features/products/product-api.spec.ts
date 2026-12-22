/**
 * FILE ROLE: Unit tests for ProductApi HTTP endpoints and query params.
 */
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ProductApi } from './product-api';

describe('ProductApi', () => {
  let api: ProductApi;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ProductApi);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('omits q param when search query is blank and sends q when present', () => {
    api.list('   ', 0, 10).subscribe();
    const emptyReq = httpMock.expectOne((r) => r.url === '/api/products' && !r.params.has('q'));
    expect(emptyReq.request.params.get('page')).toBe('0');
    expect(emptyReq.request.params.get('size')).toBe('10');
    emptyReq.flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });

    api.list(' pen ', 1, 5).subscribe();
    const filteredReq = httpMock.expectOne((r) => r.url === '/api/products' && r.params.get('q') === 'pen');
    expect(filteredReq.request.params.get('page')).toBe('1');
    filteredReq.flush({ content: [], page: 1, size: 5, totalElements: 0, totalPages: 0 });
  });

  it('calls summary, create, update (with version), and delete endpoints', () => {
    api.summary().subscribe();
    httpMock.expectOne('/api/products/summary').flush({});

    api.create({ name: 'Pen', description: null, price: 2.5 }).subscribe();
    const createReq = httpMock.expectOne('/api/products');
    expect(createReq.request.method).toBe('POST');
    createReq.flush({});

    api.update(7, { name: 'Gel Pen', description: 'Blue', price: 3, version: 1 }).subscribe();
    const updateReq = httpMock.expectOne('/api/products/7');
    expect(updateReq.request.method).toBe('PUT');
    expect(updateReq.request.body.version).toBe(1);
    updateReq.flush({});

    api.delete(7).subscribe();
    const deleteReq = httpMock.expectOne('/api/products/7');
    expect(deleteReq.request.method).toBe('DELETE');
    deleteReq.flush(null);
  });
});
