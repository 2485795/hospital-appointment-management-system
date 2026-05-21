import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass, TitleCasePipe } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { ProfileApi } from '../../../core/api/profile.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { AuthService } from '../../../core/auth/auth.service';
import { Appointment, DoctorProfile, Specialisation } from '../../../core/models/models';

@Component({
  selector: 'app-admin-doctors',
  standalone: true,
  imports: [DatePipe, NgClass, TitleCasePipe, FormsModule, ReactiveFormsModule, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './doctors.component.html',
  styleUrl:    './doctors.component.css',
})
export class AdminDoctorsComponent implements OnInit {
  private api   = inject(ProfileApi);
  private apptApi = inject(AppointmentApi);
  private auth  = inject(AuthService);
  private fb    = inject(FormBuilder);
  private route = inject(ActivatedRoute);

  data  = signal<DoctorProfile[]>([]);
  specs = signal<Specialisation[]>([]);
  q = signal('');
  spec = signal('');

  // â”€â”€ Doctor detail drawer â”€â”€
  selectedDoctor   = signal<DoctorProfile | null>(null);
  docAppointments  = signal<Appointment[]>([]);
  docApptsLoading  = signal(false);
  docTotalAppts     = computed(() => this.docAppointments().filter(a => a.status !== 'CANCELLED').length);
  docCompletedAppts = computed(() => {
    const today = new Date().toISOString().slice(0, 10);
    return this.docAppointments().filter(a =>
      a.status === 'COMPLETED' || (a.status === 'SCHEDULED' && a.appointmentDate < today)
    ).length;
  });
  docScheduledAppts = computed(() => {
    const today = new Date().toISOString().slice(0, 10);
    return this.docAppointments().filter(a =>
      a.status === 'SCHEDULED' && a.appointmentDate >= today
    ).length;
  });

  showCreate    = signal(false);
  showSpecForm  = signal(false);
  creating      = signal(false);
  addingSpec    = signal(false);
  createMsg     = signal<string | null>(null);
  createError   = signal<string | null>(null);
  lastLoadedAt  = signal<string | null>(null);

  /** Populated after a successful create â€” drives the confirmation overlay card */
  createdDoctor   = signal<DoctorProfile | null>(null);
  createdEmail    = signal('');
  createdPassword = signal('');

  // Live progress + raw server output, surfaced on screen so the user can
  // tell exactly which step worked / failed without hunting in DevTools.
  step1State    = signal<'idle' | 'busy' | 'ok' | 'fail'>('idle');
  step2State    = signal<'idle' | 'busy' | 'ok' | 'fail'>('idle');
  step1Detail   = signal<string>('');
  step2Detail   = signal<string>('');

  newSpec = '';

  newDoctor = this.fb.group({
    email:              ['', [Validators.required, Validators.email]],
    password:           ['', [
      Validators.required,
      Validators.minLength(8),
      Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/)
    ]],
    name:               ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    specialisationId:   [null as number | null, Validators.required],
    qualificationLevel: ['', Validators.required],
    experience:         [0, [Validators.required, Validators.min(0), Validators.max(60)]],
    phoneNumber:        ['', [Validators.required, Validators.pattern(/^[0-9]{10}$/)]]
  });

  filtered = computed(() => {
    const t = this.q().toLowerCase().trim();
    const s = this.spec();
    return this.data().filter(d =>
      (!t || (d.name ?? '').toLowerCase().includes(t)) &&
      (!s || this.specName(d.specialisationId) === s)
    );
  });

  initials(name?: string) {
    const p = (name ?? '').split(/\s+/).filter(Boolean);
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || '?';
  }
  specName(id?: number) { return this.specs().find(s => s.specialisationId === id)?.name ?? 'â€”'; }

  err(name: keyof typeof this.newDoctor.controls, code: string): boolean {
    const c = this.newDoctor.get(name);
    return !!c && c.touched && !!c.errors?.[code];
  }

  ngOnInit(): void {
    this.reloadAll();
    // Allow other pages to deep-link us with the create-form open.
    if (this.route.snapshot.queryParamMap.get('create') === '1') {
      this.showCreate.set(true);
    }
  }

  reloadAll(): void {
    console.info('[admin/doctors] reloadAll â†’ fetching');
    this.api.allDoctors(0, 500).subscribe({
      next: p => {
        const list: DoctorProfile[] = Array.isArray(p) ? p : (p?.content ?? []);
        console.info(
          `[admin/doctors] loaded ${list.length} doctor(s)`,
          'totalElements:', (p as any)?.totalElements,
          list
        );
        // MERGE rather than replace: never drop a row we know exists locally.
        // Keeps the row visible even if the GET is slow/stale or hits a
        // different DB instance than the POST did.
        this.data.update(prev => {
          const seen = new Set(list.map(d => d.doctorId));
          const localOnly = prev.filter(d => !seen.has(d.doctorId));
          return [...list, ...localOnly];
        });
        this.lastLoadedAt.set(new Date().toLocaleTimeString());
      },
      error: e => {
        console.error('[admin/doctors] load failed', e);
        this.createError.set(
          'Could not load doctors: ' +
          (e?.status === 0 ? 'gateway unreachable on :8083'
           : e?.status === 401 ? 'session expired â€” sign in again'
           : e?.status === 403 ? 'access denied'
           : (e?.error?.error ?? e?.message ?? `HTTP ${e?.status}`))
        );
      }
    });
    this.api.allSpecialisations().subscribe({
      next: s => { console.info(`[admin/doctors] ${(s ?? []).length} specialisation(s)`, s); this.specs.set(s ?? []); },
      error: e => console.error('[admin/doctors] specs failed', e)
    });
  }

  dismissCreated(): void {
    this.createdDoctor.set(null);
    this.createdEmail.set('');
    this.createdPassword.set('');
  }

  toggleCreate(): void {
    this.showCreate.set(!this.showCreate());
    this.createMsg.set(null);
    this.createError.set(null);
  }

  addSpec(): void {
    const name = this.newSpec.trim();
    if (!name) return;
    this.addingSpec.set(true);
    this.api.createSpecialisation({ name }).subscribe({
      next: s => {
        this.addingSpec.set(false);
        this.specs.update(arr => [...arr, s]);
        this.newSpec = '';
        this.showSpecForm.set(false);
      },
      error: () => { this.addingSpec.set(false); }
    });
  }

  suggestPassword(): void {
    const name  = this.newDoctor.controls.name.value?.trim() ?? '';
    const phone = this.newDoctor.controls.phoneNumber.value?.trim() ?? '';
    const firstName = name.split(/\s+/)[0] || 'Doctor';
    // Capitalise first letter so the pattern (requires uppercase) is met
    const first = firstName.charAt(0).toUpperCase() + firstName.slice(1).toLowerCase();
    const last4  = phone.length >= 4 ? phone.slice(-4) : phone.padStart(4, '0');
    const pw = `${first}@${last4}`;
    this.newDoctor.controls.password.setValue(pw);
  }

  createDoctor(): void {
    this.createError.set(null); this.createMsg.set(null);
    if (this.newDoctor.invalid) {
      this.newDoctor.markAllAsTouched();
      this.createError.set('Please fix the highlighted fields.');
      return;
    }

    this.creating.set(true);
    const v = this.newDoctor.getRawValue();
    // Capture credentials before the form resets
    const capturedEmail    = v.email!.trim();
    const capturedPassword = v.password!;

    // Reset progress
    this.step1State.set('busy'); this.step1Detail.set('Sending POST /auth/admin/users â€¦');
    this.step2State.set('idle'); this.step2Detail.set('');

    console.info('[admin/doctors] step 1: creating user', v.email);

    // ----- Step 1: create the user account -----
    this.auth.adminCreateUser({
      email:       v.email!.trim(),
      password:    v.password!,
      phoneNumber: v.phoneNumber!.trim(),
      role:        'DOCTOR'
    }).subscribe({
      next: authResp => {
        console.info('[admin/doctors] step 1 OK', authResp);
        this.step1State.set('ok');
        this.step1Detail.set(`User created â€” userId ${authResp.userId} (${authResp.email}).`);

        // ----- Step 2: create the doctor profile -----
        this.step2State.set('busy'); this.step2Detail.set('Sending POST /api/doctor-profiles â€¦');

        const profilePayload = {
          userId:             authResp.userId,
          name:               v.name!.trim(),
          specialisationId:   v.specialisationId!,
          qualificationLevel: v.qualificationLevel!.trim(),
          experience:         Number(v.experience),
          phoneNumber:        v.phoneNumber!.trim(),
          email:              v.email!.trim(),
          isEmployed:         true
        };
        console.info('[admin/doctors] step 2: profile payload', profilePayload);

        this.api.createDoctor(profilePayload).subscribe({
          next: profile => {
            console.info('[admin/doctors] step 2 OK', profile);
            this.creating.set(false);
            this.step2State.set('ok');
            this.step2Detail.set(`Profile saved â€” DOC-${profile.doctorId} for user ${profile.userId}.`);

            this.createMsg.set(`âœ“ Dr. ${profile.name} created and added to the list below.`);
            this.createError.set(null);
            this.newDoctor.reset({ experience: 0 });

            // Show the confirmation overlay card
            this.createdEmail.set(capturedEmail);
            this.createdPassword.set(capturedPassword);
            this.createdDoctor.set(profile);
            this.showCreate.set(false);

            // Pin the new row at the top (deduped) â€” merge keeps it even if
            // a subsequent GET returns stale data.
            this.data.update(arr => [profile, ...arr.filter(d => d.doctorId !== profile.doctorId)]);
            this.lastLoadedAt.set(new Date().toLocaleTimeString());

            setTimeout(() => this.reloadAll(), 500);
          },
          error: e => {
            this.creating.set(false);
            this.step2State.set('fail');
            const human = this.humanise(e);
            this.step2Detail.set(`HTTP ${e?.status ?? '?'} â€” ${human}`);
            this.createError.set(
              `User account was created (id ${authResp.userId}) but the doctor profile failed: ${human}.\n` +
              `You can either delete that user from hamsx.Users and try again, or fix the input and we'll retry the profile only.`
            );
            console.error('[admin/doctors] step 2 FAILED', e);
          }
        });
      },
      error: e => {
        this.creating.set(false);
        this.step1State.set('fail');
        const human = this.humanise(e);
        this.step1Detail.set(`HTTP ${e?.status ?? '?'} â€” ${human}`);
        this.createError.set(human);
        console.error('[admin/doctors] step 1 FAILED', e);
      }
    });
  }

  // â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€ Room number update â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  roomEditing   = signal(false);
  roomValue     = signal('');
  roomSaving    = signal(false);
  roomMsg       = signal<string | null>(null);

  startEditRoom(): void {
    this.roomValue.set(this.selectedDoctor()?.roomNumber ?? '');
    this.roomMsg.set(null);
    this.roomEditing.set(true);
  }

  saveRoom(): void {
    const d = this.selectedDoctor();
    if (!d) return;
    this.roomSaving.set(true);
    this.roomMsg.set(null);
    const payload = { ...d, roomNumber: this.roomValue().trim() || undefined };
    this.api.updateDoctor(d.userId, payload).subscribe({
      next: updated => {
        this.selectedDoctor.set(updated);
        this.data.update(arr => arr.map(x => x.doctorId === updated.doctorId ? updated : x));
        this.roomSaving.set(false);
        this.roomEditing.set(false);
        this.roomMsg.set('Room number updated.');
      },
      error: e => {
        this.roomSaving.set(false);
        this.roomMsg.set(this.humanise(e));
      }
    });
  }

  // â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€ Doctor detail drawer â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

  viewDoctor(d: DoctorProfile): void {
    this.selectedDoctor.set(d);
    this.roomEditing.set(false);
    this.roomMsg.set(null);
    this.docAppointments.set([]);
    this.docApptsLoading.set(true);
    this.apptApi.byDoctor(d.doctorId, 0, 200).subscribe({
      next: p => {
        // Sort: most recent first
        const sorted = (p.content ?? []).sort((a, b) =>
          b.appointmentDate.localeCompare(a.appointmentDate));
        this.docAppointments.set(sorted);
        this.docApptsLoading.set(false);
      },
      error: () => this.docApptsLoading.set(false)
    });
  }

  closeDrawer(): void {
    this.selectedDoctor.set(null);
    this.docAppointments.set([]);
  }


  // â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€ helpers for the progress panel â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

  badgeFor(state: 'idle' | 'busy' | 'ok' | 'fail'): string {
    switch (state) {
      case 'busy': return 'bg-amber-100 text-amber-700';
      case 'ok':   return 'bg-emerald-100 text-emerald-700';
      case 'fail': return 'bg-rose-100   text-rose-700';
      default:     return 'bg-ink-100    text-ink-500';
    }
  }
  markFor(state: 'idle' | 'busy' | 'ok' | 'fail', fallback: string): string {
    switch (state) {
      case 'ok':   return 'âœ“';
      case 'fail': return 'âœ•';
      case 'busy': return 'â‹¯';
      default:     return fallback;
    }
  }

  /** Turn an HttpErrorResponse into a single readable line. */
  private humanise(e: any): string {
    if (e?.status === 0)
      return 'Cannot reach the gateway on :8083 (or auth/profile services down)';
    if (e?.status === 401)
      return e?.error?.error || 'Authentication failed â€” sign out and sign back in as admin';
    if (e?.status === 403)
      return 'Forbidden â€” your token does not have ROLE_ADMIN';
    if (e?.status === 409)
      return e?.error?.error || e?.error?.message || 'Conflict â€” already exists';
    if ((e?.status === 400 || e?.status === 422) && e?.error && typeof e.error === 'object') {
      return Object.entries(e.error)
        .filter(([k]) => !['timestamp', 'status', 'path'].includes(k))
        .map(([k, v]) => `${k}: ${v}`)
        .join(' Â· ') || 'Validation failed';
    }
    if (typeof e?.error === 'string') return e.error;
    if (e?.error?.error)    return e.error.error;
    if (e?.error?.message)  return e.error.message;
    if (e?.message)         return e.message;
    return `Unexpected error (HTTP ${e?.status ?? '?'})`;
  }
}
