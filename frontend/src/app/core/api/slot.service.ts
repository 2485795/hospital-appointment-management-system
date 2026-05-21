import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Slot } from '../models/models';

@Injectable({ providedIn: 'root' })
export class SlotApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiBaseUrl}/api/slots`;

  /** Public — all available future slots, optionally filtered by doctor. */
  allAvailable(): Observable<Slot[]> {
    return this.http.get<Slot[]>(`${this.base}/available`);
  }
  /**
   * Diagnostics-grade fetch: returns the raw last-N slot rows directly
   * from the repository, bypassing any service-layer filter that might
   * be running stale. The patient book uses this so the patient is never
   * blocked by a not-yet-restarted backend.
   */
  rawRecent(limit = 500): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/_diag/recent?limit=${limit}`);
  }
  availableByDoctor(doctorId: number): Observable<Slot[]> {
    return this.http.get<Slot[]>(`${this.base}/available/doctor/${doctorId}`);
  }

  /** Doctor's available slots for a specific date. */
  byDoctorAndDate(doctorId: number, date: string): Observable<Slot[]> {
    const params = new HttpParams().set('date', date);
    return this.http.get<Slot[]>(`${this.base}/${doctorId}`, { params });
  }

  // ── State transitions (auth required) ───────────────────────────
  hold(slotId: number):   Observable<Slot> { return this.http.put<Slot>(`${this.base}/${slotId}/hold`, null); }
  book(slotId: number):   Observable<Slot> { return this.http.put<Slot>(`${this.base}/${slotId}/book`, null); }
  cancel(slotId: number): Observable<Slot> { return this.http.put<Slot>(`${this.base}/${slotId}/cancel`, null); }

  /** Doctor: create one or many slots. */
  create(doctorId: number, date: string, startTime: string): Observable<Slot> {
    return this.http.post<Slot>(this.base, { doctorId, date, startTime });
  }
  createBulk(doctorId: number, date: string, startTimes: string[]): Observable<Slot[]> {
    return this.http.post<Slot[]>(`${this.base}/bulk`, { doctorId, date, startTimes });
  }
  block(slotId: number): Observable<Slot> {
    return this.http.put<Slot>(`${this.base}/${slotId}/block`, null);
  }
}
