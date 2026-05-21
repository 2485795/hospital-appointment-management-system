import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { MedicalApi } from '../../../core/api/medical.service';
import { Appointment, DoctorProfile, MedicalDocument, MedicalHistory, Specialisation } from '../../../core/models/models';
import { environment } from '../../../../environments/environment';

interface PatientRow {
  patientId:   number;
  patientName: string;
  visits:      number;
  lastVisit:   string;
}

@Component({
  selector: 'app-doctor-patients',
  standalone: true,
  imports: [DatePipe, NgClass, FormsModule, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './patients.component.html',
  styleUrl:    './patients.component.css',
})
export class DoctorPatientsComponent implements OnInit, OnDestroy {
  private auth = inject(AuthService);
  private prof = inject(ProfileApi);
  private api  = inject(AppointmentApi);
  private med  = inject(MedicalApi);

  appts          = signal<Appointment[]>([]);
  loading        = signal(true);
  q              = signal('');

  // Patient selection state
  selectedPatient  = signal<PatientRow | null>(null);
  history          = signal<MedicalHistory[]>([]);
  historyLoading   = signal(false);

  // Record detail modal state
  selectedRecord = signal<MedicalHistory | null>(null);

  // Doctor profile map: doctorId â†’ DoctorProfile (for showing who added each record)
  doctorMap = signal<Map<number, DoctorProfile>>(new Map());
  // Specialisation map: specialisationId â†’ name (e.g. 2 â†’ "Cardiology")
  specMap   = signal<Map<number, string>>(new Map());

  // Blob URL cache for image previews in the record modal
  private blobCache = new Map<number, string>();
  docBlobUrls = signal<Map<number, string>>(new Map());

  // â”€â”€ Patient list â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  rows = computed<PatientRow[]>(() => {
    const today   = new Date().toISOString().slice(0, 10);
    const grouped = new Map<number, PatientRow>();

    for (const a of this.appts()) {
      if (a.status === 'CANCELLED') continue;
      let row = grouped.get(a.patientId);
      if (!row) {
        row = { patientId: a.patientId, patientName: a.patientName, visits: 0, lastVisit: '' };
        grouped.set(a.patientId, row);
      }
      row.visits++;
      const isPast = a.status === 'COMPLETED' || a.appointmentDate <= today;
      if (isPast && a.appointmentDate > row.lastVisit) {
        row.lastVisit = a.appointmentDate;
      }
    }
    return [...grouped.values()].sort((x, y) => y.lastVisit.localeCompare(x.lastVisit));
  });

  filtered = computed(() => {
    const t = this.q().toLowerCase().trim();
    return t ? this.rows().filter(r => r.patientName.toLowerCase().includes(t)) : this.rows();
  });

  // â”€â”€ Helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  initials(name: string): string {
    const p = name?.split(/\s+/).filter(Boolean) ?? [];
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || '?';
  }

  avatarColor(patientId: number): string {
    return `av-${patientId % 6}`;
  }

  docUrl(id: number): string { return `${environment.apiBaseUrl}/api/documents/${id}`; }

  // â”€â”€ Doctor info helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  doctorName(id: number): string {
    return this.doctorMap().get(id)?.name ?? `Dr. #${id}`;
  }

  /** Returns the specialization name (e.g. "Cardiology") for the given doctorId. */
  doctorSpec(id: number): string {
    const specId = this.doctorMap().get(id)?.specialisationId;
    if (specId == null) return '';
    return this.specMap().get(specId) ?? '';
  }

  /** Load doctor profiles for any doctorIds not yet in the cache. */
  private loadDoctorProfiles(records: MedicalHistory[]): void {
    const seen = this.doctorMap();
    const unique = [...new Set(records.map(h => h.doctorId))];
    for (const did of unique) {
      if (!seen.has(did)) {
        this.prof.doctorById(did).subscribe({
          next: d => this.doctorMap.update(m => new Map(m).set(did, d)),
          error: () => {}
        });
      }
    }
  }

  // â”€â”€ Image blob URL helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  isImage(fileType?: string): boolean {
    return !!fileType?.startsWith('image/');
  }

  getBlobUrl(docId: number): string | null {
    return this.docBlobUrls().get(docId) ?? null;
  }

  /** Pre-fetch image documents as blobs so they render inline without auth issues. */
  private loadDocBlobs(docs: MedicalDocument[]): void {
    for (const d of docs) {
      if (!this.isImage(d.fileType)) continue;   // only pre-fetch images for inline preview
      if (this.blobCache.has(d.documentId)) continue;
      this.med.downloadBlob(d.documentId).subscribe({
        next: blob => {
          const url = URL.createObjectURL(blob);
          this.blobCache.set(d.documentId, url);
          this.docBlobUrls.update(m => new Map(m).set(d.documentId, url));
        },
        error: () => {}
      });
    }
  }

  /**
   * Download a document via HttpClient (auth token included).
   * Uses cached blob if already fetched, otherwise fetches on demand.
   */
  downloadDoc(d: MedicalDocument): void {
    const cached = this.blobCache.get(d.documentId);
    if (cached) {
      this.triggerBlobDownload(cached, d);
      return;
    }
    this.med.downloadBlob(d.documentId).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        this.blobCache.set(d.documentId, url);
        this.docBlobUrls.update(m => new Map(m).set(d.documentId, url));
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

  // â”€â”€ Patient selection â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  viewPatient(p: PatientRow): void {
    this.selectedPatient.set(p);
    this.selectedRecord.set(null);
    this.history.set([]);
    this.historyLoading.set(true);
    this.med.byPatient(p.patientId).subscribe({
      next: r => {
        const records = r.data ?? [];
        this.history.set(records);
        this.historyLoading.set(false);
        this.loadDoctorProfiles(records);
      },
      error: () => this.historyLoading.set(false),
    });
  }

  backToList(): void {
    this.selectedPatient.set(null);
    this.history.set([]);
    this.selectedRecord.set(null);
  }

  // â”€â”€ Record detail modal â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  openRecord(h: MedicalHistory): void {
    this.selectedRecord.set(h);
    // Pre-fetch blobs for all documents in this record (images shown inline, others downloadable)
    if (h.documents?.length) {
      this.loadDocBlobs(h.documents);
    }
  }

  closeRecord(): void { this.selectedRecord.set(null); }

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) return;

    // Load all specialisations once so doctorSpec() can resolve names like "Cardiology"
    this.prof.allSpecialisations().subscribe({
      next: specs => {
        const m = new Map<number, string>();
        specs.forEach((s: Specialisation) => m.set(s.specialisationId, s.name));
        this.specMap.set(m);
      }
    });

    this.prof.doctorByUserId(uid).subscribe({
      next: d => this.api.byDoctor(d.doctorId, 0, 500).subscribe({
        next: page => { this.appts.set(page.content); this.loading.set(false); },
        error: () => this.loading.set(false),
      }),
    });
  }

  ngOnDestroy(): void {
    // Revoke all blob object URLs to avoid memory leaks
    for (const url of this.blobCache.values()) {
      URL.revokeObjectURL(url);
    }
    this.blobCache.clear();
  }
}
