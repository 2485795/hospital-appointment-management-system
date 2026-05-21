import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { DoctorProfile, Page, PatientProfile, Specialisation } from '../models/models';

@Injectable({ providedIn: 'root' })
export class ProfileApi {
  private readonly http     = inject(HttpClient);
  private readonly patients = `${environment.apiBaseUrl}/api/patient-profiles`;
  private readonly doctors  = `${environment.apiBaseUrl}/api/doctor-profiles`;
  private readonly specs    = `${environment.apiBaseUrl}/api/specialisations`;

  // ── Patient profiles ──
  createPatient(p: Partial<PatientProfile>): Observable<PatientProfile> {
    return this.http.post<PatientProfile>(this.patients, p);
  }
  patientByUserId(userId: number): Observable<PatientProfile> {
    return this.http.get<PatientProfile>(`${this.patients}/user/${userId}`);
  }
  patientById(patientId: number): Observable<PatientProfile> {
    return this.http.get<PatientProfile>(`${this.patients}/${patientId}`);
  }
  updatePatient(userId: number, p: Partial<PatientProfile>): Observable<PatientProfile> {
    return this.http.put<PatientProfile>(`${this.patients}/user/${userId}`, p);
  }
  deactivatePatient(userId: number): Observable<string> {
    return this.http.put(`${this.patients}/user/${userId}/deactivate`, null, { responseType: 'text' });
  }
  allPatients(page = 0, size = 20): Observable<Page<PatientProfile>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<PatientProfile>>(this.patients, { params });
  }

  // ── Doctor profiles ──
  createDoctor(d: Partial<DoctorProfile>): Observable<DoctorProfile> {
    return this.http.post<DoctorProfile>(this.doctors, d);
  }
  doctorByUserId(userId: number): Observable<DoctorProfile> {
    return this.http.get<DoctorProfile>(`${this.doctors}/user/${userId}`);
  }
  doctorById(doctorId: number): Observable<DoctorProfile> {
    return this.http.get<DoctorProfile>(`${this.doctors}/${doctorId}`);
  }
  updateDoctor(userId: number, d: Partial<DoctorProfile>): Observable<DoctorProfile> {
    return this.http.put<DoctorProfile>(`${this.doctors}/user/${userId}`, d);
  }
  allDoctors(page = 0, size = 20): Observable<Page<DoctorProfile>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<DoctorProfile>>(this.doctors, { params });
  }

  // ── Specialisations ──
  allSpecialisations(): Observable<Specialisation[]> {
    return this.http.get<Specialisation[]>(this.specs);
  }
  createSpecialisation(s: Partial<Specialisation>): Observable<Specialisation> {
    return this.http.post<Specialisation>(this.specs, s);
  }
}
