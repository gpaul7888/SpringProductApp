/**
 * FILE ROLE: Component unit test for SignupPage validation and navigation.
 */
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../../core/auth/auth.service';
import { SignupPage } from './signup-page';

describe('SignupPage', () => {
  it('blocks invalid submissions and routes to /products on valid signup', async () => {
    const signup = vi.fn(() => of({ id: 'u1', email: 'ada@example.com', fullName: 'Ada', role: 'USER', createdAt: '' }));
    await TestBed.configureTestingModule({
      imports: [SignupPage],
      providers: [provideRouter([]), { provide: AuthService, useValue: { signup } }],
    }).compileComponents();

    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(SignupPage);
    const component = fixture.componentInstance as unknown as {
      form: { setValue: (v: { fullName: string; email: string; password: string }) => void };
      submit: () => void;
    };

    component.submit();
    expect(signup).not.toHaveBeenCalled();

    component.form.setValue({ fullName: 'Ada', email: 'ada@example.com', password: 'password123' });
    component.submit();

    expect(signup).toHaveBeenCalledWith({ fullName: 'Ada', email: 'ada@example.com', password: 'password123' });
    expect(navigateSpy).toHaveBeenCalledWith(['/products']);
  });
});
