import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { NgClass } from '@angular/common';

import { IconComponent } from '../../../shared/ui/icon.component';
import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, NgClass, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './register.component.html',
  styleUrl:    './register.component.css',
})
export class RegisterComponent {
  private fb     = inject(FormBuilder);
  private auth   = inject(AuthService);
  private router = inject(Router);

  show        = signal(false);
  showConfirm = signal(false);
  loading     = signal(false);
  error       = signal<string | null>(null);

  steps = [
    { title: 'Create your account',    sub: 'Register with your email and set a secure password'     },
    { title: 'Complete your profile',  sub: 'Add your personal details and age'                       },
    { title: 'Book an appointment',    sub: 'Choose a doctor, pick a date and confirm your visit'    },
  ];

  rules = [
    { key: 'len'     as const, label: '8+ characters'    },
    { key: 'upper'   as const, label: 'Uppercase letter'  },
    { key: 'digit'   as const, label: 'One number'        },
    { key: 'special' as const, label: 'Special character' },
  ];

  form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [
      Validators.required,
      Validators.minLength(8),
      Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/)
    ]],
    confirmPassword: ['', Validators.required]
  });

  showError(name: 'email' | 'password' | 'confirmPassword', err: string): boolean {
    const c = this.form.get(name);
    return !!c && c.touched && !!c.errors?.[err];
  }

  passwordMismatch(): boolean {
    const c = this.form.controls.confirmPassword;
    return c.touched && c.value !== this.form.controls.password.value;
  }

  check(rule: 'len' | 'upper' | 'lower' | 'digit' | 'special'): boolean {
    const v = this.form.controls.password.value || '';
    switch (rule) {
      case 'len':     return v.length >= 8;
      case 'upper':   return /[A-Z]/.test(v);
      case 'lower':   return /[a-z]/.test(v);
      case 'digit':   return /\d/.test(v);
      case 'special': return /[^A-Za-z0-9]/.test(v);
    }
  }

  submit(): void {
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      const c = this.form.controls;
      if (c.email.errors)    { this.error.set('Please enter a valid email.'); return; }
      if (c.password.errors) {
        this.error.set('Password must be 8+ chars with uppercase, number and special character.');
        return;
      }
      this.error.set('Please fill in all required fields.');
      return;
    }
    if (this.passwordMismatch()) {
      this.error.set('Passwords do not match.');
      return;
    }
    this.loading.set(true);
    this.auth.register({
      email:    this.form.controls.email.value.trim(),
      password: this.form.controls.password.value,
      role:     'PATIENT'
    }).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigateByUrl('/patient');
      },
      error: err => {
        this.loading.set(false);
        let msg: string | null = null;
        if (err?.status === 0)  msg = 'Cannot reach the server. Is the gateway running?';
        else if (typeof err?.error === 'string') msg = err.error;
        else if (err?.error?.error) msg = err.error.error;
        else if (err?.error && typeof err.error === 'object')
          msg = Object.entries(err.error).map(([k, v]) => `${k}: ${v}`).join(' Â· ');
        this.error.set(msg || `Registration failed (HTTP ${err?.status ?? '?'}).`);
      }
    });
  }
}
