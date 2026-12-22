/**
 * FILE ROLE: Unit tests for functional route guards (authGuard, guestGuard).
 */
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { authGuard, guestGuard } from './auth.guards';
import { AuthService } from './auth.service';

describe('auth guards', () => {
  const route = {} as ActivatedRouteSnapshot;
  const state = {} as RouterStateSnapshot;

  function setup(token: string | null): Router {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { token: vi.fn(() => token) } },
      ],
    });
    return TestBed.inject(Router);
  }

  it('authGuard allows navigation with a valid token and redirects guests to /login', () => {
    setup('jwt-token');
    expect(TestBed.runInInjectionContext(() => authGuard(route, state))).toBe(true);

    TestBed.resetTestingModule();
    const router = setup(null);
    const result = TestBed.runInInjectionContext(() => authGuard(route, state));
    expect(result).toBeInstanceOf(UrlTree);
    expect(router.serializeUrl(result as UrlTree)).toBe('/login');
  });

  it('guestGuard redirects authenticated users to /products and allows guests', () => {
    const router = setup('jwt-token');
    const result = TestBed.runInInjectionContext(() => guestGuard(route, state));
    expect(result).toBeInstanceOf(UrlTree);
    expect(router.serializeUrl(result as UrlTree)).toBe('/products');

    TestBed.resetTestingModule();
    setup(null);
    expect(TestBed.runInInjectionContext(() => guestGuard(route, state))).toBe(true);
  });
});
