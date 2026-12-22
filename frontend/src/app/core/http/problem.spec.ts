/**
 * FILE ROLE: Unit tests for RFC 9457 error formatting helper errorMessage().
 */
import { HttpErrorResponse } from '@angular/common/http';
import { errorMessage } from './problem';

describe('errorMessage', () => {
  it('returns fallback for non-HTTP errors', () => {
    expect(errorMessage(new Error('boom'), 'Fallback')).toBe('Fallback');
  });

  it('reports unreachable backend on status 0', () => {
    const err = new HttpErrorResponse({ status: 0 });
    expect(errorMessage(err)).toContain('Cannot reach the server');
  });

  it('joins field validation errors from ProblemDetail.errors', () => {
    const err = new HttpErrorResponse({
      status: 400,
      error: { title: 'Validation failed', errors: { name: 'Required.', price: 'Too low.' } },
    });
    expect(errorMessage(err)).toBe('Required. Too low.');
  });

  it('uses ProblemDetail.detail when errors map is absent', () => {
    const err = new HttpErrorResponse({
      status: 409,
      error: { title: 'Concurrent update', detail: 'Reload and try again.' },
    });
    expect(errorMessage(err)).toBe('Reload and try again.');
  });

  it('explains unavailable services on 502/503/504', () => {
    const err = new HttpErrorResponse({ status: 503 });
    expect(errorMessage(err)).toContain('starting or unavailable');
  });
});
