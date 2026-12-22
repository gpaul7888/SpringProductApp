/**
 * FILE ROLE: TypeScript interfaces for authentication payloads and browser session.
 * WHY IT EXISTS: Mirrors auth-service Java records (UserResponse, AuthResponse,
 * LoginRequest, SignupRequest) so frontend/backend field mismatches are caught at build time.
 *
 * CONNECTIONS: Imported by auth.service.ts (and transitively login-page.ts / signup-page.ts).
 *
 * CRUD DATA FLOW (auth payload types):
 * - PREVIOUS FILE: login-page.ts / signup-page.ts (builds LoginRequest / SignupRequest)
 * - NEXT FILE:     auth.service.ts (mirrors auth-service DTOs: AuthResponse, UserResponse)
 */
/** Mirrors auth-service's UserResponse record. */
export interface User {
  id: string;
  email: string;
  fullName: string;
  role: 'USER' | 'ADMIN';
  createdAt: string;
}

/** Mirrors auth-service's AuthResponse record. */
export interface AuthResponse {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  user: User;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface SignupRequest extends LoginRequest {
  fullName: string;
}

/** What the browser keeps between page loads. */
export interface AuthSession {
  accessToken: string;
  expiresAt: number;
  user: User;
}
