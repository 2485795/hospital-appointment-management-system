import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { IconComponent } from '../../../shared/ui/icon.component';
import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './login.component.html',
  styleUrl:    './login.component.css',
})
export class LoginComponent {
  private fb     = inject(FormBuilder);
  private auth   = inject(AuthService);
  private router = inject(Router);

  show    = signal(false);
  loading = signal(false);
  error   = signal<string | null>(null);

  features = [
    { label: 'Book & manage appointments easily',    path: 'M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z' },
    { label: 'Access complete patient records',       path: 'M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z' },
    { label: 'Secure, role-based access control',    path: 'M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z' },
  ];

  touched(name: 'email' | 'password'): boolean {
    return !!this.form.get(name)?.touched;
  }

  form = this.fb.nonNullable.group({
    email:    ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]]
  });

  submit(): void {
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      const c = this.form.controls;
      if (c.email.errors)    { this.error.set('Please enter a valid email.'); return; }
      if (c.password.errors) { this.error.set('Password must be at least 6 characters.'); return; }
      this.error.set('Please fill in email and password.');
      return;
    }
    this.loading.set(true);
    this.auth.login({
      email:    this.form.controls.email.value.trim(),
      password: this.form.controls.password.value
    }).subscribe({
      next: () => {
        this.loading.set(false);
        const target = this.auth.homeRoute();
        this.router.navigateByUrl(target).then(ok => {
          if (!ok) this.error.set(`Could not navigate to ${target}.`);
        });
      },
      error: err => {
        this.loading.set(false);
        let msg: string | null = null;
        if (err?.status === 0)        msg = 'Cannot reach the server. Is the gateway running?';
        else if (err?.status === 423) msg = err?.error?.error || 'Account locked. Try again later.';
        else if (err?.status === 401) msg = err?.error?.error || 'Invalid email or password.';
        else if (typeof err?.error === 'string') msg = err.error;
        else if (err?.error?.error)   msg = err.error.error;
        else if (err?.error && typeof err.error === 'object')
          msg = Object.entries(err.error).map(([k, v]) => `${k}: ${v}`).join(' Â· ');
        this.error.set(msg || `Sign in failed (HTTP ${err?.status ?? '?'}).`);
      }
    });
  }
}
