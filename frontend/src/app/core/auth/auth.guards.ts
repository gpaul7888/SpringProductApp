/**
 * FILE ROLE: Functional route guards protecting authenticated and guest-only pages.
 * WHY IT EXISTS: Stops unauthenticated users from opening /products (redirecting to
 * /login) and stops logged-in users from seeing /login or /signup again.
 *
 * CONNECTIONS & DATA FLOW: Registered in app.routes.ts -> reads AuthService.token()
 * (which also clears expired sessions) -> returns true or a redirect UrlTree.
 *
 * CRUD DATA FLOW (navigation guard):
 * - PREVIOUS FILE: app.routes.ts
 * - NEXT FILE:     reads auth.service.ts token() -> products-page.ts (if logged in) or login-page.ts
 */
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Pages that need a login. */
export const authGuard: CanActivateFn = () => {
  // Inject AuthService and Router in the functional guard context.
  const auth = inject(AuthService);
  const router = inject(Router);
  // Allow navigation only when a non-expired token exists; otherwise redirect to /login.
  return auth.token() ? true : router.createUrlTree(['/login']);
};

/** Login/signup pages: already logged-in users go straight to the products page. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  // Redirect authenticated users to /products; allow guests to view login/signup.
  return auth.token() ? router.createUrlTree(['/products']) : true;
};
