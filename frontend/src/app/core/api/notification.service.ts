import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Notification, Page } from '../models/models';

@Injectable({ providedIn: 'root' })
export class NotificationApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiBaseUrl}/api/notifications`;

  // ── Patient ──
  byPatient(patientId: number, page = 0, size = 20): Observable<Page<Notification>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Notification>>(`${this.base}/patient/${patientId}`, { params });
  }
  unreadByPatient(patientId: number): Observable<Notification[]> {
    return this.http.get<Notification[]>(`${this.base}/patient/unread/${patientId}`);
  }
  unreadCountPatient(patientId: number): Observable<number> {
    return this.http.get<number>(`${this.base}/patient/unread/count/${patientId}`);
  }
  markAllReadPatient(patientId: number): Observable<string> {
    return this.http.patch(`${this.base}/patient/read-all/${patientId}`, null, { responseType: 'text' });
  }

  // ── Doctor ──
  byDoctor(doctorId: number, page = 0, size = 20): Observable<Page<Notification>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Notification>>(`${this.base}/doctor/${doctorId}`, { params });
  }
  unreadByDoctor(doctorId: number): Observable<Notification[]> {
    return this.http.get<Notification[]>(`${this.base}/doctor/unread/${doctorId}`);
  }
  unreadCountDoctor(doctorId: number): Observable<number> {
    return this.http.get<number>(`${this.base}/doctor/unread/count/${doctorId}`);
  }
  markAllReadDoctor(doctorId: number): Observable<string> {
    return this.http.patch(`${this.base}/doctor/read-all/${doctorId}`, null, { responseType: 'text' });
  }

  // ── Common ──
  markRead(notificationId: number): Observable<Notification> {
    return this.http.patch<Notification>(`${this.base}/${notificationId}/read`, null);
  }

  /** Diagnostics-grade lookup — returns notifications whose patient_id OR doctor_id matches any id in the list. */
  byAnyId(ids: number[]): Observable<Notification[]> {
    const params = ids.map(i => `ids=${i}`).join('&');
    return this.http.get<Notification[]>(`${this.base}/_any?${params}`);
  }

  // ── Admin ──
  all(page = 0, size = 100): Observable<Page<Notification>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Notification>>(`${this.base}/all`, { params });
  }
  delete(notificationId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${notificationId}`);
  }
}
