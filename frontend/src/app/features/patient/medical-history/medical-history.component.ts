import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { MedicalApi } from '../../../core/api/medical.service';
import { MedicalDocument, MedicalHistory, DoctorProfile } from '../../../core/models/models';

@Component({
  selector: 'app-patient-history',
  standalone: true,
  imports: [DatePipe, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './medical-history.component.html',
  styleUrl:    './medical-history.component.css',
})
export class PatientHistoryComponent implements OnInit, OnDestroy {
  private auth = inject(AuthService);
  private prof = inject(ProfileApi);
  private med  = inject(MedicalApi);

  records        = signal<MedicalHistory[]>([]);
  doctorMap      = signal<Map<number, string>>(new Map());
  loading        = signal(true);
  selectedRecord = signal<MedicalHistory | null>(null);

  openRecord(h: MedicalHistory): void  { this.selectedRecord.set(h); }
  closeRecord(): void                   { this.selectedRecord.set(null); }

  // Blob cache for authenticated document downloads
  private blobCache = new Map<number, string>();

  doctorName(doctorId: number): string {
    return this.doctorMap().get(doctorId) ?? `#${doctorId}`;
  }

  /** Download a document via HttpClient so the JWT token is included in the request. */
  downloadDoc(d: MedicalDocument): void {
    const cached = this.blobCache.get(d.documentId);
    if (cached) { this.triggerBlobDownload(cached, d); return; }

    this.med.downloadBlob(d.documentId).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        this.blobCache.set(d.documentId, url);
        this.triggerBlobDownload(url, d);
      },
      error: () => {}
    });
  }

  private triggerBlobDownload(blobUrl: string, d: MedicalDocument): void {
    const ext = d.fileType === 'application/pdf' ? '.pdf'
              : d.fileType === 'image/jpeg'       ? '.jpg'
              : d.fileType === 'image/png'        ? '.png'
              : '';
    const a = document.createElement('a');
    a.href = blobUrl;
    a.download = `${d.scanType.replace(/\s+/g, '_')}_${d.documentId}${ext}`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
  }

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) { this.loading.set(false); return; }

    // Load doctor profiles to resolve names
    this.prof.allDoctors(0, 200).subscribe({
      next: page => {
        const list: DoctorProfile[] = Array.isArray(page) ? page : (page?.content ?? []);
        const map = new Map<number, string>();
        list.forEach(d => { if (d.doctorId && d.name) map.set(d.doctorId, d.name); });
        this.doctorMap.set(map);
      }
    });

    this.med.byPatient(uid).subscribe({
      next: r => { this.records.set(r.data ?? []); this.loading.set(false); },
      error: e => {
        this.loading.set(false);
        console.warn('[patient/history] load failed', e?.status);
      }
    });
  }

  ngOnDestroy(): void {
    for (const url of this.blobCache.values()) URL.revokeObjectURL(url);
    this.blobCache.clear();
  }
}
