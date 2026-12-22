/**
 * FILE ROLE: Unit test for the root App shell component.
 * WHY IT EXISTS: Verifies logged-out header rendering without touching any backend.
 * CONNECTIONS: Tests app.ts / app.html with mocked HTTP and empty router.
 */
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('renders the brand and no logout button when logged out', async () => {
    // Render <app-root> with an empty localStorage session.
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const element = fixture.nativeElement as HTMLElement;

    // Verify brand link renders and authenticated session bar stays hidden.
    expect(element.querySelector('.brand')?.textContent).toContain('Product Platform');
    expect(element.querySelector('.session')).toBeNull();
  });
});
