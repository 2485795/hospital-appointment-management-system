import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { ApiResponse, FileUploadResponse, MedicalDocument, MedicalHistory } from '../models/models';

@Injectable({ providedIn: 'root' })
export class MedicalApi {
  private readonly http   = inject(HttpClient);
  private readonly base   = `${environment.apiBaseUrl}/api/medical-history`;
  private readonly docs   = `${environment.apiBaseUrl}/api/documents`;

  // ── History ──
  byPatient(patientId: number): Observable<ApiResponse<MedicalHistory[]>> {
    return this.http.get<ApiResponse<MedicalHistory[]>>(`${this.base}/patient/${patientId}`);
  }
  byDoctor(doctorId: number): Observable<ApiResponse<MedicalHistory[]>> {
    return this.http.get<ApiResponse<MedicalHistory[]>>(`${this.base}/doctor/${doctorId}`);
  }
  getById(historyId: number): Observable<ApiResponse<MedicalHistory>> {
    return this.http.get<ApiResponse<MedicalHistory>>(`${this.base}/${historyId}`);
  }
  create(req: Partial<MedicalHistory>): Observable<ApiResponse<MedicalHistory>> {
    return this.http.post<ApiResponse<MedicalHistory>>(this.base, req);
  }
  update(historyId: number, req: Partial<MedicalHistory>): Observable<ApiResponse<MedicalHistory>> {
    return this.http.put<ApiResponse<MedicalHistory>>(`${this.base}/${historyId}`, req);
  }
  delete(historyId: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.base}/${historyId}`);
  }

  // ── Documents ──
  upload(historyId: number, file: File, scanType = 'General'): Observable<ApiResponse<FileUploadResponse>> {
    const fd = new FormData();
    fd.append('file', file);
    fd.append('scanType', scanType);
    return this.http.post<ApiResponse<FileUploadResponse>>(`${this.docs}/upload/${historyId}`, fd);
  }
  documentsByHistory(historyId: number): Observable<ApiResponse<MedicalDocument[]>> {
    return this.http.get<ApiResponse<MedicalDocument[]>>(`${this.docs}/history/${historyId}`);
  }
  downloadUrl(documentId: number): string {
    return `${this.docs}/${documentId}`;
  }
  /** Fetch document as a Blob via HttpClient (auth headers included). */
  downloadBlob(documentId: number): Observable<Blob> {
    return this.http.get(`${this.docs}/${documentId}`, { responseType: 'blob' });
  }
  deleteDocument(documentId: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.docs}/${documentId}`);
  }
}
