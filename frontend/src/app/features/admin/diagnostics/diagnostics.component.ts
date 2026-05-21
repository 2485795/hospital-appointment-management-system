import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { DiagnosticsApi, DiagnosticsBundle } from '../../../core/api/diagnostics.service';

interface Check {
  name: string;
  ok: boolean;
  detail: string;
  hint?: string;
}

@Component({
  selector: 'app-admin-diagnostics',
  standalone: true,
  imports: [DatePipe, NgClass, FormsModule, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './diagnostics.component.html',
  styleUrl:    './diagnostics.component.css',
})
export class AdminDiagnosticsComponent implements OnInit {
  private api = inject(DiagnosticsApi);

  bundle    = signal<DiagnosticsBundle | null>(null);
  loading   = signal(false);
  cleaning  = signal(false);
  realigning = signal(false);
  realignMsg = signal<string | null>(null);
  lastRun   = signal<Date | null>(null);

  // Distinct doctor_ids found in slot table
  slotDoctorIds = signal<number[]>([]);
  // Real doctor profiles (id + name + userId)
  doctorOptions = signal<{ doctorId: number; userId: number; name: string }[]>([]);
  // Form state for the realign UI: { '4': 2 } means move id 4 â†’ 2
  realignTargets: Record<number, number | undefined> = {};

  // Orphan-doctor (user-without-profile) state
  doctorUsers      = signal<any[]>([]);
  doctorProfileUserIds = signal<number[]>([]);
  deleting         = signal<number | null>(null);
  deleteMsg        = signal<string | null>(null);

  orphanDoctors = computed<any[]>(() => {
    const seen = new Set(this.doctorProfileUserIds());
    return this.doctorUsers().filter(u => !seen.has(u.userId));
  });

  initials(email?: string): string {
    if (!email) return '?';
    return email.split('@')[0]!.slice(0, 2).toUpperCase();
  }

  titleCase(s: string): string {
    return s.charAt(0).toUpperCase() + s.slice(1).toLowerCase();
  }

  /** Slot doctor_ids that have no matching profile. */
  orphanIds = computed<number[]>(() => {
    const profileIds = new Set(this.doctorOptions().map(d => d.doctorId));
    return this.slotDoctorIds().filter(id => !profileIds.has(id));
  });
  profileIds = computed(() => this.doctorOptions().map(d => d.doctorId));
  hasAnyTarget(): boolean {
    return Object.values(this.realignTargets).some(v => typeof v === 'number');
  }

  corruptCount = computed(() => {
    const s: any = this.bundle()?.slots;
    if (!s || s.error) return 0;
    return (s.corruptNullDate ?? 0) + (s.corruptNullTime ?? 0);
  });

  checks = computed<Check[]>(() => {
    const b = this.bundle();
    if (!b) return [];
    const out: Check[] = [];

    // Auth
    const a: any = b.auth;
    if (a?.error) {
      out.push({ name: 'Auth service', ok: false, detail: a.error, hint: 'Start hams-auth (port 8081)' });
    } else {
      out.push({
        name: 'Auth service',
        ok: a.admins >= 1,
        detail: `${a.totalUsers} users Â· ${a.admins} admin Â· ${a.doctors} doctors Â· ${a.patients} patients`,
        hint: a.admins === 0 ? 'Restart hams-auth â€” bootstrap will create admin@hams.com' : undefined
      });
    }

    // Profile
    const p: any = b.profile;
    if (p?.error) {
      out.push({ name: 'Profile service', ok: false, detail: p.error, hint: 'Start profile-management-service (9093)' });
    } else {
      const okSpecs = p.specialisations >= 1;
      out.push({
        name: 'Profile service',
        ok: okSpecs,
        detail: `${p.doctors} doctor profiles Â· ${p.patients} patient profiles Â· ${p.specialisations} specialisations`,
        hint: !okSpecs ? 'Restart profile-management-service to seed the 10 default specialisations.' : undefined
      });

      out.push({
        name: 'Doctor accounts have profiles',
        ok: a?.doctors === p.doctors,
        detail: `${a?.doctors ?? '?'} DOCTOR users vs ${p.doctors} doctor profiles`,
        hint: a?.doctors !== p.doctors
            ? 'Some doctor users have no profile yet. They must sign in and complete /doctor/profile.'
            : undefined
      });

      out.push({
        name: 'Patient accounts have profiles',
        ok: a?.patients === p.patients,
        detail: `${a?.patients ?? '?'} PATIENT users vs ${p.patients} patient profiles`,
        hint: a?.patients !== p.patients
            ? 'Some patients have not completed /patient/profile yet â€” they cannot book.'
            : undefined
      });
    }

    // Slots
    const s: any = b.slots;
    if (s?.error) {
      out.push({ name: 'Slot service', ok: false, detail: s.error, hint: 'Start doctor-schedule-service (9092)' });
    } else {
      const corrupt = (s.corruptNullDate ?? 0) + (s.corruptNullTime ?? 0);
      const slotStatus = Object.entries(s.byStatus ?? {})
        .map(([k, v]) => `${v} ${this.titleCase(k)}`).join(' Â· ');
      out.push({
        name: 'Slot data integrity',
        ok: corrupt === 0,
        detail: `${s.total} total slots Â· ${slotStatus}${corrupt > 0 ? ` Â· ${corrupt} corrupt` : ''}`,
        hint: corrupt > 0 ? 'Click the red "Delete corrupt slots" button above.' : undefined
      });
      const perDoc = s.availablePerDoctor ?? {};
      const docKeys = Object.keys(perDoc);
      const docMap = new Map(this.doctorOptions().map(d => [String(d.doctorId), d.name]));
      out.push({
        name: 'Patients can find bookable slots',
        ok: docKeys.length > 0,
        detail: docKeys.length
          ? `Doctors with available slots: ${docKeys.map(k => (docMap.get(k) ? 'Dr. ' + docMap.get(k) : 'DOC-' + k) + ' (' + perDoc[k] + ')').join(', ')}`
          : 'No doctor has any available slots right now',
        hint: !docKeys.length ? 'A doctor must publish slots via /doctor/schedule.' : undefined
      });
    }

    // Appointments
    const ap: any = b.appts;
    if (ap?.error) {
      out.push({ name: 'Appointment service', ok: false, detail: ap.error, hint: 'Start appointment-scheduling-service (9091)' });
    } else {
      const apptStatus = Object.entries(ap.byStatus ?? {})
        .map(([k, v]) => `${v} ${this.titleCase(k)}`).join(' Â· ');
      out.push({
        name: 'Appointment service',
        ok: true,
        detail: `${ap.total} total appointments Â· ${apptStatus}`
      });
    }

    // Notification service
    const n: any = b.notifs;
    if (n?.error) {
      out.push({ name: 'Notification service', ok: false, detail: n.error, hint: 'Start notification-service (8085)' });
    } else {
      out.push({
        name: 'Notification service',
        ok: true,
        detail: `${n?.total ?? 0} notifications Â· ${n?.unread ?? 0} unread`
      });
    }

    return out;
  });

  ngOnInit(): void { this.run(); }

  run(): void {
    this.loading.set(true);
    this.realignMsg.set(null);
    this.api.bundle().subscribe({
      next: b => {
        this.bundle.set(b);
        this.lastRun.set(new Date());
        this.loading.set(false);

        // Orphan-detection inputs (slot ids, profile ids, user lists)
        forkJoin({
          slotIds:        this.api.distinctSlotDoctorIds(),
          docProfiles:    this.api.allDoctorProfiles(),
          docUsers:       this.api.listUsers('DOCTOR'),
          profileUserIds: this.api.doctorUserIds()
        }).subscribe({
          next: ({ slotIds, docProfiles, docUsers, profileUserIds }) => {
            this.slotDoctorIds.set(slotIds ?? []);
            const list = (docProfiles?.content ?? docProfiles ?? []) as any[];
            this.doctorOptions.set(list.map((d: any) => ({
              doctorId: d.doctorId, userId: d.userId, name: d.name
            })));
            this.doctorUsers.set(docUsers ?? []);
            this.doctorProfileUserIds.set(profileUserIds ?? []);
            // Reset realign form
            this.realignTargets = {};
            this.orphanIds().forEach(id => this.realignTargets[id] = undefined);
          }
        });
      },
      error: () => this.loading.set(false)
    });
  }

  applyRealign(): void {
    const map: Record<string, number> = {};
    for (const [from, to] of Object.entries(this.realignTargets)) {
      if (typeof to === 'number') map[from] = to;
    }
    if (!Object.keys(map).length) return;
    if (!confirm(
        `Move slots:\n` +
        Object.entries(map).map(([f, t]) => `   doctor_id ${f} â†’ ${t}`).join('\n') +
        `\n\nProceed?`
    )) return;
    this.realigning.set(true);
    this.realignMsg.set(null);
    this.api.realignSlots(map).subscribe({
      next: r => {
        this.realigning.set(false);
        this.realignMsg.set(`âœ“ Realigned ${r.total} slot row(s). Patients can now find them.`);
        this.run();
      },
      error: () => { this.realigning.set(false); }
    });
  }

  cleanCorrupt(): void {
    if (!confirm('Delete every slot row with NULL date or time?')) return;
    this.cleaning.set(true);
    this.api.deleteCorruptSlots().subscribe({
      next: r => { this.cleaning.set(false); alert(`Deleted ${r.deleted} corrupt slot(s).`); this.run(); },
      error: () => this.cleaning.set(false)
    });
  }

  deleteUser(u: any): void {
    if (!confirm(
      `Delete the orphan account "${u.email}" (UID-${u.userId})?\n\n` +
      `This permanently removes the user from hamsx.Users. ` +
      `It cannot be undone. The doctor would need to register again.`
    )) return;
    this.deleting.set(u.userId);
    this.deleteMsg.set(null);
    this.api.deleteUser(u.userId).subscribe({
      next: r => {
        this.deleting.set(null);
        this.deleteMsg.set(r.deleted
          ? `âœ“ Deleted ${r.email}`
          : `Could not delete: ${r.reason}`);
        this.run();
      },
      error: e => {
        this.deleting.set(null);
        this.deleteMsg.set('Delete failed: ' + (e?.error?.error || e?.message || 'unknown error'));
      }
    });
  }
}
