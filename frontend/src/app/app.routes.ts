/**
 * FILE ROLE: Client-side route table with lazy loading and access guards.
 * WHY IT EXISTS: Decides which page component loads for /login, /signup, and
 * /products, and prevents guests from opening /products or signed-in users from /login.
 *
 * CONNECTIONS & DATA FLOW:
 * - Registered in app.config.ts via provideRouter().
 * - Uses core/auth/auth.guards.ts (authGuard, guestGuard).
 * - Lazy-loads features/auth/login-page.ts, signup-page.ts, and features/products/products-page.ts.
 *
 * CRUD DATA FLOW (route gate):
 * - PREVIOUS FILE: app.config.ts (or router.navigate() from login-page.ts / signup-page.ts / auth.service.ts)
 * - NEXT FILE:     core/auth/auth.guards.ts -> products-page.ts (or login-page.ts / signup-page.ts)
 */
import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guards';

/** Pages are lazy-loaded: each route downloads its code only when first visited. */
export const routes: Routes = [
  // Default landing path redirects straight to /products (authGuard handles guests -> /login).
  { path: '', pathMatch: 'full', redirectTo: 'products' },
  {
    path: 'login',
    title: 'Log in · Product Platform',
    // Redirects already signed-in users away from the login screen to /products.
    canActivate: [guestGuard],
    // Code-splits LoginPage into a lazy bundle downloaded only when visited.
    loadComponent: () => import('./features/auth/login-page').then((m) => m.LoginPage),
  },
  {
    path: 'signup',
    title: 'Sign up · Product Platform',
    // Redirects already signed-in users away from registration to /products.
    canActivate: [guestGuard],
    // Lazy-loads SignupPage on demand.
    loadComponent: () => import('./features/auth/signup-page').then((m) => m.SignupPage),
  },
  {
    path: 'products',
    title: 'Products · Product Platform',
    // Blocks guests without a valid token and redirects them to /login.
    canActivate: [authGuard],
    // Lazy-loads ProductsPage only after passing authGuard.
    loadComponent: () => import('./features/products/products-page').then((m) => m.ProductsPage),
  },
  // Catch-all wildcard for unknown URLs.
  { path: '**', redirectTo: 'products' },
];
