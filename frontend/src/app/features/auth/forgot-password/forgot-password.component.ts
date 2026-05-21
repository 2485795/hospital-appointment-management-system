import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { IconComponent } from '../../../shared/ui/icon.component';
import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './forgot-password.component.html',
  styleUrl:    './forgot-password.component.css',
})
export class ForgotPasswordComponent {
  private fb   = inject(FormBuilder);
  private auth = inject(AuthService);

  show        = signal(false);
  showConfirm = signal(false);
  loading     = signal(false);
  error       = signal<string | null>(null);
  done        = signal(false);

  form = this.fb.nonNullable.group({
    email:           ['', [Validators.required, Validators.email]],
    newPassword:     ['', [
      Validators.required,
      Validators.minLength(8),
      Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/)
    ]],
    confirmPassword: ['', Validators.required]
  });

  get f() { return this.form.controls; }

  mismatch(): boolean {
    const c = this.f.confirmPassword;
    return c.touched && c.value !== this.f.newPassword.value;
  }

  submit(): void {
    this.error.set(null);
    this.form.markAllAsTouched();

    if (this.form.invalid) {
      if (this.f.email.errors)       { this.error.set('Please enter a valid email.'); return; }
      if (this.f.newPassword.errors) { this.error.set('Password must be 8+ chars with uppercase, number and special character.'); return; }
      return;
    }
    if (this.mismatch()) {
      this.error.set('Passwords do not match.');
      return;
    }

    this.loading.set(true);
    this.auth.resetPassword(
      this.f.email.value.trim(),
      this.f.newPassword.value
    ).subscribe({
      next: () => {
        this.loading.set(false);
        this.done.set(true);
      },
      error: err => {
        this.loading.set(false);
        let msg: string | null = null;
        if (err?.status === 0)                          msg = 'Cannot reach the server.';
        else if (typeof err?.error === 'string')        msg = err.error;
        else if (err?.error?.error)                     msg = err.error.error;
        else if (err?.error?.message)                   msg = err.error.message;
        this.error.set(msg || `Reset failed (HTTP ${err?.status ?? '?'}).`);
      }
    });
  }
}
