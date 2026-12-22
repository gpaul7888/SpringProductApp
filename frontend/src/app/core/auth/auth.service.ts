/**
 * FILE ROLE: Singleton session manager and HTTP client for /api/auth/*.
 * WHY IT EXISTS: Single source of truth for the logged-in user, JWT storage in
 * localStorage, expiry check in token(), and logout navigation.
 *
 * DATA FLOW:
 * - login()/signup(): called by login-page.ts / signup-page.ts -> POST /api/auth/*
 *   -> proxy.conf.json -> api-gateway -> auth-service AuthController -> saves AuthSession
 *   in localStorage + updates `session` signal (auto-updating app.html header).
 * - token(): read by auth.guards.ts (route access) and auth.interceptor.ts (Bearer header).
 * - Note: user() / isAuthenticated() read `session()` directly without re-checking expiresAt.
 *
 * CONNECTIONS: Uses auth.models.ts; tested by auth.service.spec.ts.
 *
 * CRUD DATA FLOW (auth step 3 / token provider):
 * - PREVIOUS FILE: features/auth/login-page.ts or signup-page.ts (or auth.guards.ts / auth.interceptor.ts)
 * - NEXT FILE:     core/auth/auth.interceptor.ts -> proxy.conf.json -> api-gateway -> auth-service
 * - RETURN FLOW:   stores AuthResponse in localStorage + signal -> login/signup page navigates to /products
 */
import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Injectable, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, map, tap } from 'rxjs';
import { AuthResponse, AuthSession, LoginRequest, SignupRequest, User } from './auth.models';

// Key under which the serialised AuthSession is saved in browser localStorage.
const STORAGE_KEY = 'product-platform.session';

/**
 * Holds the logged-in session as a signal. Components read `user()` / `isAuthenticated()`
 * and re-render automatically when it changes.
 *
 * Note: the token lives in localStorage for simplicity. Production apps often prefer an
 * HttpOnly cookie set by a backend-for-frontend, which page scripts cannot read.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  // Detect browser vs SSR execution before touching window.localStorage.
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  // Active timeout handle that clears the session automatically when expiresAt is reached.
  private expiryTimer: ReturnType<typeof setTimeout> | null = null;

  // Reactive signal holding the active session (hydrated from localStorage on boot).
  private readonly session = signal<AuthSession | null>(this.restore());

  // Derived read-only signal exposing the current user only while the session is unexpired.
  readonly user = computed<User | null>(() => {
    const current = this.session();
    return current && current.expiresAt > Date.now() ? current.user : null;
  });
  // Derived read-only boolean signal reflecting whether a valid, unexpired session exists.
  readonly isAuthenticated = computed(() => this.user() !== null);

  constructor() {
    const current = this.session();
    if (current) {
      this.scheduleExpiry(current.expiresAt);
    }
  }

  /** Current token, or null when logged out or expired. */
  token(): string | null {
    const current = this.session();
    // If expired client-side, immediately clear state + localStorage and return null.
    if (current && current.expiresAt <= Date.now()) {
      this.clear();
      return null;
    }
    return current?.accessToken ?? null;
  }

  // Calls POST /api/auth/login, persists the returned session, and emits the User.
  login(request: LoginRequest): Observable<User> {
    return this.http.post<AuthResponse>('/api/auth/login', request).pipe(
      tap((response) => this.store(response)),
      map((response) => response.user),
    );
  }

  // Calls POST /api/auth/signup, persists the returned session, and emits the created User.
  signup(request: SignupRequest): Observable<User> {
    return this.http.post<AuthResponse>('/api/auth/signup', request).pipe(
      tap((response) => this.store(response)),
      map((response) => response.user),
    );
  }

  // Clears session state + storage and redirects to /login.
  logout(): void {
    this.clear();
    void this.router.navigate(['/login']);
  }

  // Converts AuthResponse expiresIn (seconds) to an absolute epoch ms expiry and persists it.
  private store(response: AuthResponse): void {
    const session: AuthSession = {
      accessToken: response.accessToken,
      expiresAt: Date.now() + response.expiresIn * 1000,
      user: response.user,
    };
    this.session.set(session);
    this.scheduleExpiry(session.expiresAt);
    if (this.isBrowser) {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    }
  }

  // Resets the session signal, cancels any expiry timer, and deletes localStorage entry.
  private clear(): void {
    if (this.expiryTimer !== null) {
      clearTimeout(this.expiryTimer);
      this.expiryTimer = null;
    }
    this.session.set(null);
    if (this.isBrowser) {
      localStorage.removeItem(STORAGE_KEY);
    }
  }

  // Schedules automatic UI logout at token expiry (clamped to JS max 32-bit timeout).
  private scheduleExpiry(expiresAt: number): void {
    if (!this.isBrowser) {
      return;
    }
    if (this.expiryTimer !== null) {
      clearTimeout(this.expiryTimer);
    }
    const delayMs = Math.min(Math.max(0, expiresAt - Date.now()), 2_147_483_647);
    this.expiryTimer = setTimeout(() => this.clear(), delayMs);
  }

  // Rehydrates a non-expired session from localStorage safely (ignores corrupt JSON).
  private restore(): AuthSession | null {
    if (!this.isBrowser) {
      return null;
    }
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      const session = raw ? (JSON.parse(raw) as AuthSession) : null;
      return session && session.expiresAt > Date.now() ? session : null;
    } catch {
      return null;
    }
  }
}
