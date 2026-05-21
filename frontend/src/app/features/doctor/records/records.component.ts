import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { MedicalApi } from '../../../core/api/medical.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { Appointment, FileUploadResponse, MedicalDocument, MedicalHistory } from '../../../core/models/models';

function localIso(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

interface PendingFile {
  file: File;
  scanType: string;
  previewUrl: string;   // blob URL for images, '' for non-images
  isImage: boolean;
}

@Component({
  selector: 'app-doctor-records',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './records.component.html',
  styleUrl:    './records.component.css',
})
export class DoctorRecordsComponent implements OnInit {
  private auth = inject(AuthService);
  private prof = inject(ProfileApi);
  private med  = inject(MedicalApi);
  private app  = inject(AppointmentApi);
  private fb   = inject(FormBuilder);

  /** Available scan / document type labels for the file picker. */
  readonly SCAN_TYPES = [
    'General', 'X-Ray', 'MRI', 'CT Scan',
    'Ultrasound', 'Blood Report', 'ECG', 'Pathology Report'
  ];

  doctorId     = signal<number | null>(null);
  records      = signal<MedicalHistory[]>([]);
  appts        = signal<Appointment[]>([]);
  loading      = signal(true);
  saving       = signal(false);
  msg          = signal<string | null>(null);
  error        = signal<string | null>(null);

  /** How many recent records to show in the side panel. 0 = show all. */
  recentLimit  = signal<number>(5);

  /** Pill options shown in the panel header. */
  readonly limitOptions: { label: string; value: number }[] = [
    { label: '3',   value: 3  },
    { label: '5',   value: 5  },
    { label: '10',  value: 10 },
    { label: 'All', value: 0  },
  ];

  /** Derived slice used in the template â€” recomputes whenever records or limit changes. */
  visibleRecords = computed(() => {
    const all = this.records();
    const lim = this.recentLimit();
    return lim === 0 ? all : all.slice(0, lim);
  });

  // â”€â”€ File-upload state â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  pendingFiles = signal<PendingFile[]>([]);
  dragOver     = signal(false);

  // â”€â”€ Patient picker â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  patientSearch   = signal('');
  patientDropOpen = signal(false);
  selectedPatient = signal<{ patientId: number; patientName: string; lastAppt: string } | null>(null);

  form = this.fb.group({
    patientId:    [null as number | null, Validators.required],
    dateOfVisit:  [localIso(new Date()), Validators.required],
    followUpDate: [''],
    symptoms:     [''],
    diagnosis:    [''],
    notes:        ['']
  });

  // â”€â”€ Patient list helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  uniquePatients() {
    const map = new Map<number, { patientId: number; patientName: string; lastAppt: string }>();
    for (const a of this.appts()) {
      const ex = map.get(a.patientId);
      if (!ex || a.appointmentDate > ex.lastAppt)
        map.set(a.patientId, { patientId: a.patientId, patientName: a.patientName, lastAppt: a.appointmentDate });
    }
    return [...map.values()].sort((a, b) => a.patientName.localeCompare(b.patientName));
  }

  filteredPatients() {
    const q = this.patientSearch().toLowerCase().trim();
    return this.uniquePatients().filter(p =>
      !q || p.patientName.toLowerCase().includes(q) || String(p.patientId).includes(q)
    );
  }

  pickPatient(p: { patientId: number; patientName: string; lastAppt: string }): void {
    this.selectedPatient.set(p);
    this.form.controls.patientId.setValue(p.patientId);
    this.patientDropOpen.set(false);
    this.patientSearch.set('');
  }

  clearPatient(): void {
    this.selectedPatient.set(null);
    this.form.controls.patientId.setValue(null);
    this.patientSearch.set('');
    this.patientDropOpen.set(false);
  }

  fmtDate(iso: string): string {
    const [y, m, d] = iso.split('-');
    const months = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
    return `${parseInt(d)} ${months[parseInt(m) - 1]} ${y}`;
  }

  patientName(patientId: number): string {
    return this.appts().find(a => a.patientId === patientId)?.patientName ?? '';
  }

  // â”€â”€ File-upload handlers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

  onFileSelect(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.addFiles(input.files);
    input.value = ''; // allow re-selecting the same file
  }

  onDragOver(event: DragEvent): void { event.preventDefault(); this.dragOver.set(true); }
  onDragLeave(): void                { this.dragOver.set(false); }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.dragOver.set(false);
    this.addFiles(event.dataTransfer?.files);
  }

  private addFiles(files: FileList | null | undefined): void {
    if (!files) return;
    for (const file of Array.from(files)) {
      const isImage = file.type.startsWith('image/');
      this.pendingFiles.update(list => [
        ...list,
        { file, scanType: 'General', previewUrl: isImage ? URL.createObjectURL(file) : '', isImage }
      ]);
    }
  }

  removePending(i: number): void {
    this.pendingFiles.update(list => {
      const f = list[i];
      if (f.previewUrl) URL.revokeObjectURL(f.previewUrl);
      return list.filter((_, idx) => idx !== i);
    });
  }

  setScanType(i: number, type: string): void {
    this.pendingFiles.update(list =>
      list.map((f, idx) => idx === i ? { ...f, scanType: type } : f)
    );
  }

  fileSize(bytes: number): string {
    return bytes < 1024 * 1024
      ? `${(bytes / 1024).toFixed(0)} KB`
      : `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  }

  // â”€â”€ Save record (+ optional file uploads) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

  save(): void {
    const did = this.doctorId();
    if (!did || this.form.invalid) return;

    this.saving.set(true);
    this.msg.set(null);
    this.error.set(null);

    this.med.create({ ...this.form.value, doctorId: did } as any).subscribe({
      next: r => {
        const newRecord = r.data!;
        const files = this.pendingFiles();

        const doReset = () => {
          this.form.reset({ dateOfVisit: localIso(new Date()) });
          this.clearPatient();
        };

        if (files.length && newRecord?.historyId) {
          // Upload all pending files in parallel after record creation
          const uploads = files.map(f =>
            this.med.upload(newRecord.historyId, f.file, f.scanType)
          );
          forkJoin(uploads).subscribe({
            next: docs => {
              // Map FileUploadResponse â†’ MedicalDocument shape for local display
              const documents: MedicalDocument[] = docs.map(d => ({
                documentId: d.data!.documentId,
                historyId:  newRecord.historyId,
                fileUrl:    d.data!.fileUrl,
                fileType:   d.data!.fileType,
                scanType:   d.data!.scanType,
                uploadedAt: new Date().toISOString(),
              }));
              const withDocs: MedicalHistory = { ...newRecord, documents };
              this.records.update(arr => [withDocs, ...arr]);
              files.forEach(f => { if (f.previewUrl) URL.revokeObjectURL(f.previewUrl); });
              this.pendingFiles.set([]);
              this.saving.set(false);
              this.msg.set(`Record saved with ${docs.length} attachment(s).`);
              doReset();
            },
            error: () => {
              // Record was saved; file upload partially failed
              this.records.update(arr => [newRecord, ...arr]);
              this.pendingFiles.set([]);
              this.saving.set(false);
              this.msg.set('Record saved. Some files could not be uploaded â€” try attaching them later.');
              doReset();
            }
          });
        } else {
          this.records.update(arr => [newRecord, ...arr]);
          this.saving.set(false);
          this.msg.set('Record saved successfully.');
          this.pendingFiles.set([]);
          doReset();
        }
      },
      error: e => {
        this.saving.set(false);
        this.error.set(e?.error?.error || 'Could not save record.');
      }
    });
  }

  // â”€â”€ Init â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) return;
    this.prof.doctorByUserId(uid).subscribe({
      next: d => {
        this.doctorId.set(d.doctorId);
        this.app.byDoctor(d.doctorId, 0, 500).subscribe({
          next: p => this.appts.set(p.content)
        });
        // Records are stored with doctorId = profile PK, so query with d.doctorId.
        this.med.byDoctor(d.doctorId).subscribe({
          next: r => { this.records.set(r.data ?? []); this.loading.set(false); },
          error: () => this.loading.set(false)
        });
      }
    });
  }
}
