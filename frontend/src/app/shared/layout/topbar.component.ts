import { ChangeDetectionStrategy, Component, Input, inject } from '@angular/core';
import { IconComponent } from '../ui/icon.component';
import { NgClass } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [IconComponent, NgClass, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './topbar.component.css',
  template: `
    <header class="topbar-root flex items-start justify-between px-8 py-6">

      <!-- ── Left: greeting block ── -->
      <div class="min-w-0 flex-1">

        <!-- Main title / greeting -->
        <h1 [ngClass]="titleClass">{{ title }}</h1>

        <!-- Subtitle + optional specialty chip -->
        @if (subtitle) {
          <div class="subtitle-row">
            <span class="subtitle-date">{{ subtitle }}</span>
            @if (spec) {
              <span [ngClass]="specChipClass">{{ spec }}</span>
            }
          </div>
        }
      </div>

      <!-- ── Right: portal badge + bell + avatar ── -->
      <div class="flex items-center gap-3 ml-6 mt-1">

        <span class="px-3 py-1.5 rounded-full text-sm font-semibold capitalize"
              [ngClass]="badgeClass">{{ portal }} Portal</span>

        <a [routerLink]="notifRoute"
           class="relative w-10 h-10 rounded-full bg-white border border-ink-100
                  grid place-content-center hover:bg-ink-50 transition-colors">
          <app-icon name="bell" [size]="18" />
          @if (unread > 0) {
            <span class="absolute -top-1 -right-1 bg-rose-500 text-white text-[10px] font-bold
                         rounded-full w-5 h-5 grid place-content-center">{{ unread }}</span>
          }
        </a>

        <div class="w-10 h-10 rounded-full grid place-content-center font-semibold text-white"
             [ngClass]="avatarClass">{{ computedInitials }}</div>
      </div>

    </header>
  `
})
export class TopbarComponent {
  private auth = inject(AuthService);

  @Input({ required: true }) portal!: 'patient' | 'doctor' | 'admin';
  @Input({ required: true }) title!: string;
  @Input() subtitle = '';
  @Input() initials = '';
  @Input() unread   = 0;

  /** Specialty / role shown as a tinted chip next to the date. Leave blank to hide. */
  @Input() spec = '';

  /** ── Legacy inputs kept for backward-compat (no longer rendered) ── */
  @Input() hospital      = '';
  @Input() dept          = '';
  @Input() shift         = '';
  @Input() qualification = '';

  get computedInitials(): string {
    if (this.initials) return this.initials;
    const name = this.auth.displayName();
    if (name) {
      const p = name.trim().split(/\s+/).filter(Boolean);
      return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || 'U';
    }
    const email     = this.auth.email() ?? '';
    const local     = email.split('@')[0];
    const firstWord = local.split(/[._\-+]+/).filter(Boolean)[0] ?? '';
    return (firstWord[0] ?? 'U').toUpperCase();
  }

  get notifRoute(): string {
    switch (this.portal) {
      case 'doctor': return '/doctor/notifications';
      case 'admin':  return '/admin/notifications';
      default:       return '/patient/notifications';
    }
  }

  /** CSS class applied to the <h1> greeting — portal-specific gradient. */
  get titleClass(): string {
    switch (this.portal) {
      case 'doctor': return 'greeting-title greeting-doctor';
      case 'admin':  return 'greeting-title greeting-admin';
      default:       return 'greeting-title greeting-patient';
    }
  }

  get badgeClass(): string {
    switch (this.portal) {
      case 'doctor': return 'bg-doctor-50 text-doctor-600';
      case 'admin':  return 'bg-admin-50 text-admin-600';
      default:       return 'bg-brand-50 text-brand-600';
    }
  }

  /** CSS class applied to the specialty chip — matches the portal colour. */
  get specChipClass(): string {
    switch (this.portal) {
      case 'doctor': return 'spec-chip spec-chip-doctor';
      case 'admin':  return 'spec-chip spec-chip-admin';
      default:       return 'spec-chip spec-chip-patient';
    }
  }

  get avatarClass(): string {
    switch (this.portal) {
      case 'doctor': return 'bg-doctor-500';
      case 'admin':  return 'bg-admin-500';
      default:       return 'bg-brand-500';
    }
  }
}
