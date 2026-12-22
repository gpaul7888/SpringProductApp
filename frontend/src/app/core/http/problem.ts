/**
 * FILE ROLE: Shared HTTP error parser for RFC 9457 `application/problem+json`.
 * WHY IT EXISTS: Keeps error-formatting logic in one place so login, signup, and
 * products pages display friendly validation/conflict/downtime messages identically.
 *
 * DATA FLOW: Both backends' GlobalExceptionHandler (ProblemDetail JSON) or network/
 * gateway failures (0, 502, 503, 504) -> errorMessage() -> page `error()` signal.
 *
 * CONNECTIONS: Imported by login-page.ts, signup-page.ts, and products-page.ts.
 *
 * CRUD DATA FLOW (error return step):
 * - PREVIOUS FILE: backend GlobalExceptionHandler.java -> api-gateway -> auth.interceptor.ts
 *                  -> product-api.ts / auth.service.ts error callback
 * - NEXT FILE:     products-page.ts / login-page.ts / signup-page.ts -> alert in .html template
 */
import { HttpErrorResponse } from '@angular/common/http';

/** RFC 9457 problem body, as returned by every backend service. */
export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
  errors?: Record<string, string>;
}

/** Turns any HTTP error into one human-readable sentence for the UI. */
export function errorMessage(error: unknown, fallback = 'Something went wrong. Please try again.'): string {
  // Non-HTTP runtime errors fall back to the generic message.
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }
  // Status 0 indicates network failure / proxy or backend unreachable.
  if (error.status === 0) {
    return 'Cannot reach the server. Is the backend running?';
  }
  // Cast response body to our RFC 9457 ProblemDetail shape.
  const problem = error.error as ProblemDetail | null;
  // Prefer field-level validation messages produced by GlobalExceptionHandler.
  if (problem?.errors && Object.keys(problem.errors).length > 0) {
    return Object.values(problem.errors).join(' ');
  }
  // Otherwise use the ProblemDetail `detail` text (401/403/404/409).
  if (problem?.detail) {
    return problem.detail;
  }
  // Friendly message for gateway/upstream startup errors.
  if (error.status === 503 || error.status === 502 || error.status === 504) {
    return 'A backend service is starting or unavailable. Please try again in a few seconds.';
  }
  return fallback;
}
