/**
 * FILE ROLE: Component unit test for LoginPage validation and navigation.
 */
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../../core/auth/auth.service';
import { LoginPage } from './login-page';

describe('LoginPage', () => {
  it('submits valid credentials and navigates to /products', async () => {
    const login = vi.fn(() => of({ id: 'u1', email: 'ada@example.com', fullName: 'Ada', role: 'USER', createdAt: '' }));
    await TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [provideRouter([]), { provide: AuthService, useValue: { login } }],
    }).compileComponents();

    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(LoginPage);
    const component = fixture.componentInstance as unknown as {
      form: { setValue: (v: { email: string; password: string }) => void };
      submit: () => void;
    };

    component.form.setValue({ email: 'ada@example.com', password: 'password123' });
    component.submit();

    expect(login).toHaveBeenCalledWith({ email: 'ada@example.com', password: 'password123' });
    expect(navigateSpy).toHaveBeenCalledWith(['/products']);
  });
});
