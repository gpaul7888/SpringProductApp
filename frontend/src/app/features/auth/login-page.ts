/**
 * FILE ROLE: Smart page component for /login (lazy-loaded by app.routes.ts).
 * WHY IT EXISTS: Owns login form validation, submitting/error signals, and
 * post-login navigation to /products.
 *
 * DATA FLOW:
 * - Form submit (login-page.html) -> AuthService.login() -> POST /api/auth/login
 *   -> api-gateway -> auth-service AuthController -> stores JWT -> navigates /products.
 * - On error -> core/http/problem.ts -> sets `error` signal shown in login-page.html.
 *
 * CRUD DATA FLOW (auth step 2):
 * - PREVIOUS FILE: login-page.html (form submit)
 * - NEXT FILE:     core/auth/auth.service.ts (login())
 * - RETURN FLOW:   success -> app.routes.ts (/products) | error -> core/http/problem.ts -> login-page.html
 */
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { errorMessage } from '../../core/http/problem';

@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login-page.html',
  styleUrl: './auth-pages.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  // Non-nullable reactive form matching auth-service LoginRequest validation.
  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });
  // Disables submit button while login HTTP request is in flight.
  protected readonly submitting = signal(false);
  // Holds formatted API error message rendered in login-page.html alert banner.
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    // Stop early and reveal inline hints if client-side validation fails.
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    // POST credentials via AuthService; redirect to /products on success or display error.
    this.auth.login(this.form.getRawValue()).subscribe({
      next: () => void this.router.navigate(['/products']),
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.submitting.set(false);
      },
    });
  }
}
