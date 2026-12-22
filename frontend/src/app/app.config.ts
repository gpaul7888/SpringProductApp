/**
 * FILE ROLE: Root browser dependency-injection configuration.
 * WHY IT EXISTS: Wires global error listeners, lazy routing, and HttpClient with
 * Fetch + authInterceptor once so every service gets token attachment and 401 logout.
 *
 * CONNECTIONS: Passed to bootstrapApplication() in src/main.ts; extended by
 * app.config.server.ts. Imports app.routes.ts and core/auth/auth.interceptor.ts.
 *
 * CRUD DATA FLOW (DI wiring):
 * - PREVIOUS FILE: src/main.ts
 * - NEXT FILE:     app.routes.ts (page routing) & core/auth/auth.interceptor.ts (every HTTP call)
 */
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor } from './core/auth/auth.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    // Reports uncaught browser errors through Angular's global error handling pipeline.
    provideBrowserGlobalErrorListeners(),
    // Registers the route table and lets route params bind straight to component inputs.
    provideRouter(routes, withComponentInputBinding()),
    // Configures HttpClient with Fetch API and attaches authInterceptor to every HTTP request.
    provideHttpClient(withFetch(), withInterceptors([authInterceptor])),
  ],
};
