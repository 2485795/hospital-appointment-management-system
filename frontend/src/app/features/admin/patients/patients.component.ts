import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { ProfileApi } from '../../../core/api/profile.service';
import { MedicalApi } from '../../../core/api/medical.service';
import { AuthService } from '../../../core/auth/auth.service';
import { switchMap } from 'rxjs';
import { MedicalHistory, PatientProfile } from '../../../core/models/models';
import { environment } from '../../../../environments/environment';

@Component({
  selector: 'app-admin-patients',
  standalone: true,
  imports: [DatePipe, FormsModule, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './patients.component.html',
  styleUrl:    './patients.component.css',
})
export class AdminPatientsComponent implements OnInit {
  private api  = inject(ProfileApi);
  private med  = inject(MedicalApi);
  private auth = inject(AuthService);

  data            = signal<PatientProfile[]>([]);
  deactivated     = signal<PatientProfile[]>([]);
  loading         = signal(true);
  selected        = signal<PatientProfile | null>(null);
  history         = signal<MedicalHistory[]>([]);
  historyLoading  = signal(false);
  showDeactivated = signal(false);
  q = signal('');

  filtered = computed(() => {
    const t = this.q().toLowerCase().trim();
    if (!t) return this.data();
    return this.data().filter(p =>
      (p.name ?? '').toLowerCase().includes(t)
      || (p.bloodGroup ?? '').toLowerCase().includes(t)
      || (p.contactDetails ?? '').includes(t)
      || (p.email ?? '').toLowerCase().includes(t)
    );
  });

  initials(name?: string) {
    const p = (name ?? '').split(/\s+/).filter(Boolean);
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || '?';
  }

  ngOnInit(): void {
    this.api.allPatients(0, 500).pipe(
      switchMap(p => {
        const all = p.content ?? [];
        // Collect userIds for patients with no email in their profile
        const missing = all.filter(x => !x.email).map(x => x.userId);
        if (!missing.length) {
          return new Promise<typeof all>(resolve => resolve(all)) as any;
        }
        // Backfill emails from the auth service in one batch call
        return new Promise<typeof all>(resolve => {
          this.auth.getUserEmails(missing).subscribe({
            next: emailMap => {
              const enriched = all.map(x =>
                x.email ? x : { ...x, email: emailMap[x.userId] ?? null }
              );
              resolve(enriched);
            },
            error: () => resolve(all)   // fallback: show what we have
          });
        });
      })
    ).subscribe({
      next: (all: any) => {
        this.data.set(all.filter((x: any) => x.isActive !== false));
        this.deactivated.set(all.filter((x: any) => x.isActive === false));
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  view(p: PatientProfile): void {
    this.selected.set(p);
    this.history.set([]);
    this.historyLoading.set(true);
    // MedicalHistory.patientId is stored as the patient's JWT userId
    this.med.byPatient(p.userId).subscribe({
      next: r => { this.history.set(r.data ?? []); this.historyLoading.set(false); },
      error: () => this.historyLoading.set(false)
    });
  }

  closeDrawer(): void { this.selected.set(null); this.history.set([]); }

  docUrl(id: number): string { return `${environment.apiBaseUrl}/api/documents/${id}`; }

  deactivate(p: PatientProfile): void {
    if (!confirm(`Deactivate ${p.name}?\n\nThe patient will no longer be able to sign in. Their medical records and history are preserved.`)) return;
    // Call both: auth service (blocks login) + profile service (persists isActive=false)
    this.auth.deactivateUser(p.userId).subscribe({
      next: () => {
        this.api.deactivatePatient(p.userId).subscribe();
        this.data.update(arr => arr.filter(x => x.patientId !== p.patientId));
        this.deactivated.update(arr => [...arr, { ...p, isActive: false }]);
      },
      error: () => alert('Failed to deactivate account. Please try again.')
    });
  }
}
