import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  AuthResponse, LoginRequest, RegisterRequest, RefreshRequest, Role
} from '../models/models';

const STORAGE_KEY = 'hams.auth';

interface StoredAuth {
  accessToken:  string;
  refreshToken: string;
  expiresAt:    number;
  userId:       number;
  role:         Role;
  email:        string;
  displayName?: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http   = inject(HttpClient);
  private readonly router = inject(Router);

  /** Signal-backed reactive auth state. */
  private readonly _state = signal<StoredAuth | null>(this.readStorage());

  readonly user        = computed(() => this._state());
  readonly userId      = computed(() => this._state()?.userId ?? null);
  readonly role        = computed(() => this._state()?.role ?? null);
  readonly email       = computed(() => this._state()?.email ?? null);
  readonly displayName = computed(() => this._state()?.displayName ?? null);
  readonly isLoggedIn  = computed(() => !!this._state());

  /** Call whenever a profile is loaded — persists name so every topbar can use it. */
  setDisplayName(name: string): void {
    const curr = this._state();
    if (!curr || !name?.trim()) return;
    const updated = { ...curr, displayName: name.trim() };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(updated));
    this._state.set(updated);
  }

  // ── HTTP ──────────────────────────────────────────────────────────

  login(req: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${environment.apiBaseUrl}/auth/login`, req)
      .pipe(tap(r => this.persist(r)));
  }

  register(req: RegisterRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${environment.apiBaseUrl}/auth/register`, req)
      .pipe(tap(r => this.persist(r)));
  }

  /** Admin-only: provision a DOCTOR or ADMIN account. Does NOT log the admin out. */
  adminCreateUser(req: { email: string; password: string; role: Role; phoneNumber?: string; })
      : Observable<AuthResponse> {
    return this.http.post<AuthResponse>(
      `${environment.apiBaseUrl}/auth/admin/users`, req);
  }

  resetPassword(email: string, newPassword: string): Observable<void> {
    return this.http.post<void>(
      `${environment.apiBaseUrl}/auth/reset-password`, { email, newPassword });
  }

  refresh(): Observable<AuthResponse> {
    const refreshToken = this._state()?.refreshToken;
    return this.http
      .post<AuthResponse>(`${environment.apiBaseUrl}/auth/refresh`,
        { refreshToken } as RefreshRequest)
      .pipe(tap(r => this.persist(r)));
  }

  logout(): void {
    this.http.post(`${environment.apiBaseUrl}/auth/logout`, {}).subscribe({
      next: () => this.clearAndGoHome(),
      error: () => this.clearAndGoHome()
    });
  }

  /** Admin-only: set isActive = false so the user can no longer log in. */
  deactivateUser(userId: number): Observable<void> {
    return this.http.put<void>(
      `${environment.apiBaseUrl}/auth/admin/users/${userId}/deactivate`, null
    );
  }

  /** Admin-only: batch-fetch emails for a list of userIds. Returns { [userId]: email } map. */
  getUserEmails(userIds: number[]): Observable<Record<number, string>> {
    return this.http.post<Record<number, string>>(
      `${environment.apiBaseUrl}/auth/admin/users/emails`, userIds
    );
  }

  // ── Helpers ───────────────────────────────────────────────────────

  accessToken(): string | null { return this._state()?.accessToken ?? null; }

  hasRole(roles: Role[]): boolean {
    const r = this._state()?.role;
    return !!r && roles.includes(r);
  }

  homeRoute(): string {
    switch (this._state()?.role) {
      case 'DOCTOR':  return '/doctor';
      case 'ADMIN':   return '/admin';
      case 'PATIENT': return '/patient';
      default:        return '/login';
    }
  }

  // ── Internal ──────────────────────────────────────────────────────

  private persist(r: AuthResponse): void {
    const stored: StoredAuth = {
      accessToken:  r.accessToken,
      refreshToken: r.refreshToken,
      expiresAt:    Date.now() + (r.expiresInMs ?? 900_000),
      userId:       r.userId,
      role:         r.role,
      email:        r.email
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(stored));
    this._state.set(stored);
  }

  private clearAndGoHome(): void {
    localStorage.removeItem(STORAGE_KEY);
    this._state.set(null);
    this.router.navigateByUrl('/login');
  }

  private readStorage(): StoredAuth | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw) as StoredAuth;
      if (parsed.expiresAt < Date.now()) {
        // expired access token — session can still be revived via refresh,
        // but we treat it as anonymous until refresh succeeds.
        return parsed;
      }
      return parsed;
    } catch {
      return null;
    }
  }
}
