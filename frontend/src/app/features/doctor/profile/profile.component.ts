import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { NgClass } from '@angular/common';
import { Router } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { DoctorProfile, Specialisation } from '../../../core/models/models';

/**
 * Doctor self-service profile editor. If the doctor has no profile yet
 * (admin only created the user account), this is where they fill in
 * their clinical details to get listed.
 */
@Component({
  selector: 'app-doctor-profile',
  standalone: true,
  imports: [ReactiveFormsModule, NgClass, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './profile.component.html',
  styleUrl:    './profile.component.css',
})
export class DoctorProfilePageComponent implements OnInit {
  private auth   = inject(AuthService);
  private api    = inject(ProfileApi);
  private fb     = inject(FormBuilder);
  private router = inject(Router);

  profile = signal<DoctorProfile | null>(null);
  specs   = signal<Specialisation[]>([]);
  saving  = signal(false);
  msg     = signal<string | null>(null);
  error   = signal<string | null>(null);

  form = this.fb.group({
    name:               ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    email:              ['', [Validators.required, Validators.email]],
    phoneNumber:        ['', [Validators.required, Validators.pattern(/^[0-9]{10}$/)]],
    specialisationId:   [null as number | null, Validators.required],
    qualificationLevel: ['', Validators.required],
    experience:         [0, [Validators.required, Validators.min(0), Validators.max(60)]],
    isEmployed:         [true as boolean | null]
  });

  /** Initials derived live from the name field â€” drives the sidebar avatar. */
  get initials(): string {
    const parts = (this.form.get('name')?.value ?? '').trim().split(/\s+/).filter(Boolean);
    return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? '')).toUpperCase() || 'D';
  }

  /** Human-readable specialisation label for the sidebar. */
  get specLabel(): string {
    const id = this.form.get('specialisationId')?.value;
    return this.specs().find(s => s.specialisationId === id)?.name ?? 'â€”';
  }

  err(name: keyof typeof this.form.controls, code: string): boolean {
    const c = this.form.get(name);
    return !!c && c.touched && !!c.errors?.[code];
  }

  ngOnInit(): void {
    this.api.allSpecialisations().subscribe({ next: s => this.specs.set(s ?? []) });

    const uid = this.auth.userId();
    if (!uid) return;

    // Pre-fill email from JWT â€” saves the doctor a step on first setup.
    this.form.patchValue({ email: this.auth.email() ?? '' });

    this.api.doctorByUserId(uid).subscribe({
      next: p => {
        this.profile.set(p);
        this.form.patchValue({
          name:               p.name ?? '',
          email:              p.email ?? this.auth.email() ?? '',
          phoneNumber:        p.phoneNumber ?? '',
          specialisationId:   p.specialisationId ?? null,
          qualificationLevel: p.qualificationLevel ?? '',
          experience:         p.experience ?? 0,
          isEmployed:         p.isEmployed ?? true
        });
      },
      error: () => {
        // No profile yet â€” this is the expected state on first login.
        console.info('[doctor/profile] no profile yet â€” completing setup');
      }
    });
  }

  save(): void {
    this.error.set(null); this.msg.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Please fix the highlighted fields.');
      return;
    }

    const uid = this.auth.userId();
    if (!uid) { this.error.set('Not signed in.'); return; }

    const v = this.form.getRawValue();
    const body = {
      userId:             uid,
      name:               v.name!.trim(),
      email:              v.email!.trim(),
      phoneNumber:        v.phoneNumber!.trim(),
      specialisationId:   v.specialisationId!,
      qualificationLevel: v.qualificationLevel!.trim(),
      experience:         Number(v.experience),
      isEmployed:         v.isEmployed ?? true
    };

    this.saving.set(true);
    const op = this.profile()
      ? this.api.updateDoctor(uid, body)
      : this.api.createDoctor(body);

    op.subscribe({
      next: p => {
        this.profile.set(p);
        this.saving.set(false);
        this.msg.set(this.profile() ? 'âœ“ Profile updated.' : 'âœ“ Profile saved. You can now add schedule slots.');
        // Send them to the dashboard once it's live.
        setTimeout(() => this.router.navigateByUrl('/doctor/schedule'), 1200);
      },
      error: e => {
        this.saving.set(false);
        console.error('[doctor/profile] save failed', e);
        let msg: string | null = null;
        if (e?.status === 0)         msg = 'Cannot reach the server.';
        else if (e?.status === 403)  msg = 'You are not allowed to edit this profile.';
        else if (e?.status === 409)  msg = 'Profile already exists for your account.';
        else if (e?.status === 400 || e?.status === 422) {
          if (e?.error && typeof e.error === 'object') {
            msg = Object.entries(e.error)
              .filter(([k]) => !['timestamp','status','path'].includes(k))
              .map(([k, v]) => `${k}: ${v}`).join(' Â· ');
          } else msg = e?.error?.error ?? 'Validation failed.';
        }
        else if (typeof e?.error === 'string') msg = e.error;
        else if (e?.error?.error)    msg = e.error.error;
        this.error.set(msg || `Could not save profile (HTTP ${e?.status ?? '?'}).`);
      }
    });
  }
}
