import { ChangeDetectionStrategy, Component, OnInit, inject, signal, computed } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { PatientProfile } from '../../../core/models/models';

@Component({
  selector: 'app-patient-profile',
  standalone: true,
  imports: [ReactiveFormsModule, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './profile.component.html',
  styleUrl:    './profile.component.css',
})
export class PatientProfileComponent implements OnInit {
  protected auth = inject(AuthService);
  private fb     = inject(FormBuilder);
  private api    = inject(ProfileApi);

  profile = signal<PatientProfile | null>(null);
  saving  = signal(false);
  msg     = signal<string | null>(null);
  error   = signal<string | null>(null);

  /** Reactively tracks the age derived from the current DOB input (null = invalid/empty DOB) */
  calculatedAge = signal<number | null>(null);

  bloodGroups = ['A+','A-','B+','B-','AB+','AB-','O+','O-'];
  todayIso    = new Date().toISOString().slice(0, 10);

  form = this.fb.nonNullable.group({
    name:           ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    dateOfBirth:    ['', Validators.required],
    age:            [{ value: 0, disabled: true }],
    bloodGroup:     [''],
    contactDetails: ['', [Validators.required, Validators.pattern(/^[0-9]{10}$/)]]
  });

  err(name: keyof typeof this.form.controls, code: string): boolean {
    const c = this.form.controls[name];
    return !!c && c.touched && !!c.errors?.[code];
  }

  /** Returns the completed years between dobStr (YYYY-MM-DD) and today, or null if invalid. */
  private ageFromDob(dobStr: string): number | null {
    if (!dobStr) return null;
    const dob = new Date(dobStr);
    if (isNaN(dob.getTime())) return null;
    const today = new Date();
    let age = today.getFullYear() - dob.getFullYear();
    const monthDiff = today.getMonth() - dob.getMonth();
    if (monthDiff < 0 || (monthDiff === 0 && today.getDate() < dob.getDate())) age--;
    return age >= 0 && age <= 150 ? age : null;
  }

  initials() {
    const n = this.profile()?.name ?? this.auth.email() ?? '';
    const p = n.split(/[\s@.]+/).filter(Boolean);
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || 'P';
  }

  ngOnInit(): void {
    // Auto-calculate age whenever DOB changes
    this.form.controls.dateOfBirth.valueChanges.subscribe(dob => {
      const age = this.ageFromDob(dob);
      this.calculatedAge.set(age);
      this.form.controls.age.setValue(age ?? 0, { emitEvent: false });
    });

    const uid = this.auth.userId();
    if (!uid) return;
    this.api.patientByUserId(uid).subscribe({
      next: p => {
        this.profile.set(p);
        const dob = p.dateOfBirth ?? '';
        const age = this.ageFromDob(dob) ?? p.age ?? 0;
        this.calculatedAge.set(age || null);
        this.form.patchValue({
          name:           p.name           ?? '',
          dateOfBirth:    dob,
          age,
          bloodGroup:     p.bloodGroup     ?? '',
          contactDetails: p.contactDetails ?? ''
        });
      },
      error: () => { /* First time â€” no profile yet */ }
    });
  }

  save(): void {
    const uid = this.auth.userId();
    if (!uid) { this.error.set('Not signed in.'); return; }

    this.error.set(null);
    this.msg.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Please fix the highlighted fields.');
      return;
    }

    const v = this.form.getRawValue();

    const body: Partial<PatientProfile> = {
      userId:         uid,
      name:           v.name.trim(),
      dateOfBirth:    v.dateOfBirth,
      age:            Number(v.age),
      contactDetails: v.contactDetails.trim(),
      email:          this.auth.email() ?? undefined
    };
    if (v.bloodGroup) body.bloodGroup = v.bloodGroup;

    this.saving.set(true);
    const op = this.profile()
      ? this.api.updatePatient(uid, body)
      : this.api.createPatient(body);

    op.subscribe({
      next: p => {
        this.profile.set(p);
        this.saving.set(false);
        this.msg.set('Profile saved.');
      },
      error: e => {
        this.saving.set(false);
        console.error('[profile] save failed', e);

        let msg: string | null = null;
        if (e?.status === 0) {
          msg = 'Cannot reach the server. Is the gateway up on http://localhost:8083?';
        } else if (e?.status === 409) {
          msg = e?.error?.error || e?.error?.message || 'A profile already exists for this account.';
        } else if (e?.status === 403) {
          msg = 'You are not allowed to update this profile.';
        } else if (typeof e?.error === 'string') {
          msg = e.error;
        } else if (e?.error?.error || e?.error?.message) {
          msg = e.error.error ?? e.error.message;
        } else if (e?.error && typeof e.error === 'object') {
          // Bean-validation map: { field: 'message', ... }
          msg = Object.entries(e.error)
            .filter(([k]) => !['timestamp', 'status', 'path'].includes(k))
            .map(([k, v]) => `${k}: ${v}`)
            .join(' Â· ');
        }
        this.error.set(msg || `Could not save profile (HTTP ${e?.status ?? '?'}).`);
      }
    });
  }
}
