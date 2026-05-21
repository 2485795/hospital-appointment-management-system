import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, forkJoin, of, catchError } from 'rxjs';

import { environment } from '../../../environments/environment';

export interface DiagnosticsBundle {
  auth:     any | { error: string };
  profile:  any | { error: string };
  slots:    any | { error: string };
  appts:    any | { error: string };
  notifs:   any | { error: string };
}

@Injectable({ providedIn: 'root' })
export class DiagnosticsApi {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  /** Hit every service's diagnostic summary in parallel; tolerate failures. */
  bundle(): Observable<DiagnosticsBundle> {
    const safe = <T>(url: string) =>
      this.http.get<T>(url).pipe(catchError(e => of({ error: `HTTP ${e?.status ?? '?'} — ${e?.message ?? 'unreachable'}` } as any)));
    return forkJoin({
      auth:    safe(`${this.base}/auth/_diag/summary`),
      profile: safe(`${this.base}/api/profiles/_diag/summary`),
      slots:   safe(`${this.base}/api/slots/_diag/summary`),
      appts:   safe(`${this.base}/api/appointments/_diag/summary`),
      notifs:  safe(`${this.base}/api/notifications/_diag/summary`)
    });
  }

  recentSlots(limit = 20): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/api/slots/_diag/recent?limit=${limit}`);
  }

  deleteCorruptSlots(): Observable<{ deleted: number }> {
    return this.http.delete<{ deleted: number }>(`${this.base}/api/slots/_diag/corrupt`);
  }

  distinctSlotDoctorIds(): Observable<number[]> {
    return this.http.get<number[]>(`${this.base}/api/slots/_diag/distinct-doctor-ids`);
  }

  /** Re-stamp slot rows: { "fromId": toId }. */
  realignSlots(mapping: Record<string, number>): Observable<any> {
    return this.http.post(`${this.base}/api/slots/_diag/realign`, mapping);
  }

  /** Pulls the full doctor-profile list (admin-only, paginated underneath). */
  allDoctorProfiles(): Observable<any> {
    return this.http.get(`${this.base}/api/doctor-profiles?page=0&size=500`);
  }

  /** Per-role listing of user accounts. */
  listUsers(role?: 'DOCTOR' | 'PATIENT' | 'ADMIN'): Observable<any[]> {
    const url = role
      ? `${this.base}/auth/_diag/users?role=${role}`
      : `${this.base}/auth/_diag/users`;
    return this.http.get<any[]>(url);
  }

  /** Hard-delete an orphan user. */
  deleteUser(userId: number): Observable<any> {
    return this.http.delete(`${this.base}/auth/_diag/users/${userId}`);
  }

  /** user_ids that already have a doctor profile. */
  doctorUserIds(): Observable<number[]> {
    return this.http.get<number[]>(`${this.base}/api/profiles/_diag/doctor-user-ids`);
  }
}
