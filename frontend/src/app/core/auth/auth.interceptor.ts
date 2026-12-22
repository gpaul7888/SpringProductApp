/**
 * FILE ROLE: Functional HTTP interceptor sitting on every Angular HttpClient request.
 * WHY IT EXISTS: Automatically attaches `Authorization: Bearer <jwt>` to protected
 * /api/** calls (skipping /api/auth/**) and logs the user out on 401 responses.
 *
 * DATA FLOW:
 * - Outbound: product-api.ts (or any non-auth /api/* call) -> reads AuthService.token()
 *   -> clones request with Bearer header -> proxy.conf.json -> api-gateway -> backend.
 * - Inbound error: if backend returns 401 (expired token or restarted auth-service)
 *   -> calls AuthService.logout() -> clears localStorage and navigates to /login.
 *
 * CONNECTIONS: Registered globally in app.config.ts via withInterceptors([authInterceptor]).
 *
 * CRUD DATA FLOW (step 4):
 * - PREVIOUS FILE: features/products/product-api.ts (or core/auth/auth.service.ts)
 * - NEXT FILE:     frontend/proxy.conf.json (strict JSON, forwards /api/** to :8090)
 *                  -> api-gateway/src/main/resources/application.yml
 * - RETURN FLOW:   passes response back to product-api.ts / auth.service.ts (401 -> auth.service.ts logout())
 */
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Adds `Authorization: Bearer <token>` to API calls, and logs the user out when the
 * backend says the token is no longer valid (401) - e.g. it expired or auth-service restarted.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  // Only intercept relative backend API requests.
  const isApiCall = request.url.startsWith('/api/');
  // Skip signup/login calls because no token exists yet.
  const isAuthEndpoint = request.url.startsWith('/api/auth/');
  // Fetch the active, non-expired JWT only for protected API endpoints.
  const token = isApiCall && !isAuthEndpoint ? auth.token() : null;

  // Requests are immutable; clone to attach the Authorization Bearer header when present.
  const outgoing = token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;

  return next(outgoing).pipe(
    catchError((error: unknown) => {
      // If a protected call returns 401 (expired/revoked key), clear session and go to /login.
      if (token && error instanceof HttpErrorResponse && error.status === 401) {
        auth.logout();
      }
      // Re-throw the original error so page components can still display it.
      return throwError(() => error);
    }),
  );
};
