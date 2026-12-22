/**
 * FILE ROLE: Vitest unit tests for AuthService login persistence and logout cleanup.
 * WHY IT EXISTS: Verifies POST /api/auth/login contract, signals, and localStorage
 * clearing without running a real backend.
 *
 * CONNECTIONS: Tests core/auth/auth.service.ts using auth.models.ts and HttpTestingController.
 */
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthResponse } from './auth.models';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  const response: AuthResponse = {
    accessToken: 'header.payload.signature',
    tokenType: 'Bearer',
    expiresIn: 3600,
    user: { id: 'u1', email: 'ada@example.com', fullName: 'Ada', role: 'USER', createdAt: '2026-01-01T00:00:00Z' },
  };

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      // logout() navigates to /login, so the test router needs that route.
      providers: [provideRouter([{ path: 'login', children: [] }]), provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('stores the session after a successful login', () => {
    // Trigger POST /api/auth/login via AuthService.
    service.login({ email: 'ada@example.com', password: 'secret123' }).subscribe();

    // Assert HTTP method + URL and simulate a backend AuthResponse.
    const request = http.expectOne('/api/auth/login');
    expect(request.request.method).toBe('POST');
    request.flush(response);

    // Confirm signals and token getter reflect the logged-in session.
    expect(service.isAuthenticated()).toBe(true);
    expect(service.user()?.fullName).toBe('Ada');
    expect(service.token()).toBe('header.payload.signature');
  });

  it('clears the session on logout', () => {
    // Seed a valid logged-in session first.
    service.login({ email: 'ada@example.com', password: 'secret123' }).subscribe();
    http.expectOne('/api/auth/login').flush(response);

    // Invoke logout() and verify both memory signals and localStorage are wiped.
    service.logout();

    expect(service.isAuthenticated()).toBe(false);
    expect(service.token()).toBeNull();
    expect(localStorage.length).toBe(0);
  });

  it('treats expired sessions as logged out across token, user, and isAuthenticated', () => {
    service.login({ email: 'ada@example.com', password: 'secret123' }).subscribe();
    http.expectOne('/api/auth/login').flush({ ...response, expiresIn: -1 });

    expect(service.user()).toBeNull();
    expect(service.isAuthenticated()).toBe(false);
    expect(service.token()).toBeNull();
  });
});
