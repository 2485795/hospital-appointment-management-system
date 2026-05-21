import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, NgClass } from '@angular/common';
import { Router } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { ProfileApi } from '../../../core/api/profile.service';
import { SlotApi } from '../../../core/api/slot.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { AuthService } from '../../../core/auth/auth.service';
import { DoctorProfile, PatientProfile, Slot, Specialisation } from '../../../core/models/models';

/** Returns YYYY-MM-DD in the browser's local timezone (toISOString() uses UTC and shifts the date for UTC+ zones). */
function localIso(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

@Component({
  selector: 'app-patient-book',
  standalone: true,
  imports: [FormsModule, DatePipe, NgClass, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './book.component.html',
  styleUrl:    './book.component.css',
})
export class PatientBookComponent implements OnInit {
  private prof    = inject(ProfileApi);
  private slotApi = inject(SlotApi);
  private apptApi = inject(AppointmentApi);
  private auth    = inject(AuthService);
  private router  = inject(Router);

  specs   = signal<Specialisation[]>([]);
  doctors = signal<DoctorProfile[]>([]);

  myProfile = signal<PatientProfile | null>(null);

  doctor  = signal<DoctorProfile | null>(null);
  slot    = signal<Slot | null>(null);

  /** All available future slots for the picked doctor, across all dates. */
  allSlots  = signal<Slot[]>([]);
  /** Slots filtered to the date the user picked. */
  daySlots  = computed(() => {
    const d = this.selectedDate();
    return [...this.allSlots()
      .filter(s => s.slotDate === d)]
      .sort((a, b) => a.startTime.localeCompare(b.startTime));
  });

  todayIso     = localIso(new Date());
  selectedDate = signal<string>(this.tomorrowIso());

  loadingDoctors = signal(true);
  loadingSlots   = signal(false);
  booking        = signal(false);
  error          = signal<string | null>(null);
  success        = signal<string | null>(null);
  department     = signal('');

  filteredDoctors = computed(() => {
    if (!this.department()) return this.doctors();
    return this.doctors().filter(d => this.specName(d.specialisationId) === this.department());
  });

  /** A nicely-labelled 7-day strip starting today. */
  dateStrip = computed(() => {
    const out: { iso: string; day: string; mon: string; dow: string }[] = [];
    const start = new Date();
    start.setHours(0, 0, 0, 0);
    for (let i = 0; i < 7; i++) {
      const d = new Date(start);
      d.setDate(start.getDate() + i);
      const iso = localIso(d);
      out.push({
        iso,
        day: String(d.getDate()),
        mon: d.toLocaleString(undefined, { month: 'short' }),
        dow: d.toLocaleString(undefined, { weekday: 'short' })
      });
    }
    return out;
  });

  /** All distinct dates that have at least one slot (sorted). */
  availableDates = computed<string[]>(() =>
    [...new Set(this.allSlots().map(s => s.slotDate))].sort()
  );
  countOn(date: string): number {
    return this.allSlots().filter(s => s.slotDate === date).length;
  }

  /** Converts "HH:MM" or "HH:MM:SS" (24-hour) to "h:MM AM/PM". */
  to12h(time: string): string {
    const [hStr, mStr] = time.split(':');
    let h = parseInt(hStr, 10);
    const m = mStr ?? '00';
    const period = h >= 12 ? 'PM' : 'AM';
    h = h % 12 || 12;
    return `${h}:${m} ${period}`;
  }

  /** True if the slot's date+time is already in the past. */
  isPast(s: Slot): boolean {
    return new Date(`${s.slotDate}T${s.startTime}`) <= new Date();
  }
  pastCountForDay = computed(() => this.daySlots().filter(s => this.isPast(s)).length);

  ngOnInit(): void {
    this.prof.allSpecialisations().subscribe({ next: s => this.specs.set(s ?? []) });
    this.prof.allDoctors(0, 200).subscribe({
      next: p => { this.doctors.set(p.content ?? []); this.loadingDoctors.set(false); },
      error: () => this.loadingDoctors.set(false)
    });

    const uid = this.auth.userId();
    if (uid) {
      this.prof.patientByUserId(uid).subscribe({
        next: p => this.myProfile.set(p),
        error: () => this.myProfile.set(null)
      });
    }
  }


  pickDoctor(d: DoctorProfile): void {
    this.doctor.set(d);
    this.slot.set(null);
    this.allSlots.set([]);
    this.loadingSlots.set(true);

    // Strategy: use the diagnostics-grade /raw/recent endpoint that
    // bypasses any service-layer filter that might be running stale.
    // We then filter client-side by AVAILABLE status + the doctor's ids
    // + the past-time check. This insulates the patient experience
    // from any backend-restart timing issue.
    this.slotApi.rawRecent(500).subscribe({
      next: raw => {
        // Keep only AVAILABLE rows (the diag endpoint returns every status)
        raw = (raw ?? []).filter((s: any) => s.status === 'AVAILABLE');
        const usable = (raw ?? [])
          .map(x => this.normaliseSlot(x))
          .filter(x => this.isValidSlot(x));

        // Accept a slot if its doctor_id matches *either* the profile's
        // primary key or the doctor's user id. Print every distinct
        // doctor_id we find so debugging is one console line away.
        const candidateIds = new Set<number>([d.doctorId, d.userId].filter(Boolean) as number[]);
        const mine = usable.filter(s => candidateIds.has(s.doctorId));
        const distinct = [...new Set(usable.map(s => s.doctorId))].sort();

        console.info(
          `[patient/book] picked Dr. ${d.name} (doctorId=${d.doctorId} userId=${d.userId}). ` +
          `system has ${usable.length} usable AVAILABLE slot(s) across doctor_ids ${JSON.stringify(distinct)}; ` +
          `${mine.length} match this doctor.`,
          { allSlots: usable, mine }
        );

        this.allSlots.set(mine);
        this.loadingSlots.set(false);

        if (!this.daySlots().length && mine.length) {
          const firstDate = [...new Set(mine.map(x => x.slotDate))].sort()[0];
          if (firstDate) this.selectedDate.set(firstDate);
        }
      },
      error: e => {
        console.error('[patient/book] rawRecent() failed', e);
        this.allSlots.set([]);
        this.loadingSlots.set(false);
      }
    });
  }

  /** A slot is usable for booking only if both date and time parse cleanly. */
  private isValidSlot(s: Slot): boolean {
    if (!s.slotDate || s.slotDate === 'null') return false;
    if (!s.startTime || s.startTime === 'null') return false;
    if (!/^\d{4}-\d{2}-\d{2}$/.test(s.slotDate)) return false;
    if (!/^\d{2}:\d{2}/.test(s.startTime)) return false;
    return !isNaN(new Date(`${s.slotDate}T${s.startTime}`).getTime());
  }

  /**
   * Normalise the slot's date / time fields to ISO strings, even if the
   * backend serialises them as integer arrays (e.g. older Jackson configs
   * return LocalDate as `[2026, 5, 5]` and LocalTime as `[9, 30]`).
   */
  private normaliseSlot(s: any): Slot {
    return { ...s,
      slotDate:  this.toIsoDate(s.slotDate),
      startTime: this.toIsoTime(s.startTime)
    };
  }
  private toIsoDate(v: any): string {
    if (typeof v === 'string') return v;
    if (Array.isArray(v) && v.length >= 3) {
      const [y, m, d] = v;
      return `${y}-${String(m).padStart(2,'0')}-${String(d).padStart(2,'0')}`;
    }
    return '';
  }
  private toIsoTime(v: any): string {
    if (typeof v === 'string') return v;
    if (Array.isArray(v) && v.length >= 2) {
      const [h, mn, sc = 0] = v;
      return `${String(h).padStart(2,'0')}:${String(mn).padStart(2,'0')}:${String(sc).padStart(2,'0')}`;
    }
    return '';
  }

  pickDate(iso: string): void {
    this.selectedDate.set(iso);
    this.slot.set(null);
  }

  /** Re-query the slot service for the current doctor. */
  reloadSlots(): void {
    const d = this.doctor();
    if (d) this.pickDoctor(d);
  }

  pickSlot(s: Slot): void { this.slot.set(s); }

  initials(name?: string): string {
    if (!name) return '?';
    const p = name.split(/\s+/).filter(Boolean);
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase();
  }

  specName(id?: number): string {
    return this.specs().find(s => s.specialisationId === id)?.name ?? 'â€”';
  }

  private tomorrowIso(): string {
    const t = new Date(); t.setDate(t.getDate() + 1);
    return localIso(t);
  }

  confirm(): void {
    const d = this.doctor(), s = this.slot(), uid = this.auth.userId(), me = this.myProfile();
    if (!d || !s || !uid) return;

    // Defensive: don't ship a request the backend will reject.
    if (!this.isValidSlot(s)) {
      this.error.set(
        `This slot is corrupted (date="${s.slotDate}", time="${s.startTime}"). ` +
        `It can't be booked. Ask the doctor to delete it and add a fresh one.`
      );
      return;
    }
    if (this.isPast(s)) {
      this.error.set('This slot has already passed â€” pick a future time.');
      return;
    }

    this.booking.set(true); this.error.set(null); this.success.set(null);

    const payload = {
      patientId:       uid,
      patientName:     me?.name ?? this.auth.email() ?? 'Patient',
      doctorId:        d.doctorId,
      doctorName:      d.name,
      department:      this.specName(d.specialisationId),
      slotId:          s.slotId,
      slotTime:        s.startTime.slice(0, 5),
      appointmentDate: s.slotDate
    };
    console.info('[patient/book] confirm payload', payload);

    this.apptApi.book(payload).subscribe({
      next: appt => {
        this.booking.set(false);
        this.allSlots.update(arr => arr.filter(x => x.slotId !== s.slotId));
        this.slot.set(null);
        this.router.navigateByUrl(`/patient/appointments/${appt.appointmentId}/confirmation`);
      },
      error: e => {
        this.booking.set(false);
        console.error('[patient/book] booking failed', e);
        let msg: string | null = null;
        if (e?.status === 0)         msg = 'Cannot reach the server. Is the gateway up on :8083?';
        else if (e?.status === 409)  msg = e?.error?.error || 'This slot was just taken by another patient.';
        else if (e?.status === 403)  msg = 'You are not allowed to book on behalf of this patient.';
        else if (e?.status === 400 || e?.status === 422) {
          if (e?.error && typeof e.error === 'object') {
            msg = Object.entries(e.error)
              .filter(([k]) => !['timestamp','status','path'].includes(k))
              .map(([k, v]) => `${k}: ${v}`).join(' Â· ');
          } else msg = e?.error?.error ?? 'Validation failed.';
        }
        else if (typeof e?.error === 'string') msg = e.error;
        else if (e?.error?.error)    msg = e.error.error;
        this.error.set(msg || `Could not complete booking (HTTP ${e?.status ?? '?'}).`);
      }
    });
  }
}
