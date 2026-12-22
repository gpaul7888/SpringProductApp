/**
 * FILE ROLE: Smart page component for /signup (lazy-loaded by app.routes.ts).
 * WHY IT EXISTS: Mirrors auth-service SignupRequest rules on the client to catch
 * obvious errors before sending, manages UI signals, and routes to /products on success.
 *
 * DATA FLOW:
 * - Form submit (signup-page.html) -> AuthService.signup() -> POST /api/auth/signup
 *   -> api-gateway -> auth-service AuthController -> creates user + JWT -> /products.
 * - On 400/409 error -> core/http/problem.ts -> sets `error` signal shown in template.
 *
 * CRUD DATA FLOW (auth step 2):
 * - PREVIOUS FILE: signup-page.html (form submit)
 * - NEXT FILE:     core/auth/auth.service.ts (signup())
 * - RETURN FLOW:   success -> app.routes.ts (/products) | error -> core/http/problem.ts -> signup-page.html
 */
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { errorMessage } from '../../core/http/problem';

@Component({
  selector: 'app-signup-page',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './signup-page.html',
  styleUrl: './auth-pages.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SignupPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Same limits as auth-service's SignupRequest record, so most errors are caught before sending. */
  // Reactive form mirroring auth-service SignupRequest limits.
  protected readonly form = inject(NonNullableFormBuilder).group({
    fullName: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });
  // Disables the button during signup submission.
  protected readonly submitting = signal(false);
  // Holds formatted 400/409/network error message shown in signup-page.html.
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    // Surface validation hints before making an HTTP request.
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    // POST new user via AuthService; store returned JWT and open /products on success.
    this.auth.signup(this.form.getRawValue()).subscribe({
      next: () => void this.router.navigate(['/products']),
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.submitting.set(false);
      },
    });
  }
}
