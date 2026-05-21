import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Appointment, AppointmentRequest, Page } from '../models/models';

@Injectable({ providedIn: 'root' })
export class AppointmentApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiBaseUrl}/api/appointments`;

  book(req: AppointmentRequest): Observable<Appointment> {
    return this.http.post<Appointment>(`${this.base}/book`, req);
  }

  reschedule(appointmentId: number, newSlotId: number): Observable<Appointment> {
    const params = new HttpParams().set('newSlotId', newSlotId);
    return this.http.put<Appointment>(`${this.base}/${appointmentId}/reschedule`, null, { params });
  }

  cancel(appointmentId: number): Observable<Appointment> {
    return this.http.put<Appointment>(`${this.base}/${appointmentId}/cancel`, null);
  }

  complete(appointmentId: number): Observable<Appointment> {
    return this.http.patch<Appointment>(`${this.base}/${appointmentId}/complete`, null);
  }

  getById(id: number): Observable<Appointment> {
    return this.http.get<Appointment>(`${this.base}/${id}`);
  }

  byPatient(patientId: number, page = 0, size = 20): Observable<Page<Appointment>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Appointment>>(`${this.base}/patient/${patientId}`, { params });
  }

  byDoctor(doctorId: number, page = 0, size = 20): Observable<Page<Appointment>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Appointment>>(`${this.base}/doctor/${doctorId}`, { params });
  }
}
