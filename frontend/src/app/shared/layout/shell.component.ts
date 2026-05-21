import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { ActivatedRoute, RouterOutlet } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';

import { SidebarComponent, NavGroup } from './sidebar.component';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, SidebarComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './shell.component.css',
  template: `
    <div class="h-screen flex bg-ink-50 overflow-hidden">
      <!-- Sidebar — fixed width, always full height -->
      <app-sidebar
        class="shrink-0 sticky top-0"
        [portal]="portal()"
        [groups]="groups()"
        [displayName]="displayName()"
        [subtitle]="subtitle()" />

      <!-- Main scrolls independently — page-level changes never push the chrome -->
      <main class="flex-1 min-w-0 h-screen overflow-y-auto">
        <router-outlet />
      </main>
    </div>
  `
})
export class ShellComponent {
  private route = inject(ActivatedRoute);
  private auth  = inject(AuthService);

  portal = toSignal(
    this.route.data.pipe(map(d => (d['theme'] ?? 'patient') as 'patient' | 'doctor' | 'admin')),
    { initialValue: 'patient' as const }
  );

  groups = computed<NavGroup[]>(() => {
    switch (this.portal()) {
      case 'doctor':  return DOCTOR_NAV;
      case 'admin':   return ADMIN_NAV;
      default:        return PATIENT_NAV;
    }
  });

  displayName = computed(() => {
    // Prefer the real name cached from profile; fall back to email local-part
    const name = this.auth.displayName();
    if (name) return name;
    const e = this.auth.email() ?? 'User';
    return e.split('@')[0]!.replace(/[._-]/g, ' ').replace(/\b\w/g, c => c.toUpperCase());
  });

  subtitle = computed(() => {
    const r = this.auth.role();
    return r ? `${r.charAt(0) + r.slice(1).toLowerCase()}` : '';
  });
}

const PATIENT_NAV: NavGroup[] = [
  { title: 'My Health', items: [
    { label: 'Overview',         icon: 'dashboard', link: '/patient/dashboard' },
    { label: 'My Appointments',  icon: 'calendar',  link: '/patient/appointments' },
    { label: 'Book Appointment', icon: 'plus',      link: '/patient/book' },
    { label: 'Medical History',  icon: 'notes',     link: '/patient/medical-history' }
  ]},
  { title: 'Account', items: [
    { label: 'My Profile',    icon: 'user', link: '/patient/profile' },
    { label: 'Notifications', icon: 'bell', link: '/patient/notifications' }
  ]}
];

const DOCTOR_NAV: NavGroup[] = [
  { title: 'Clinical', items: [
    { label: 'Dashboard',       icon: 'dashboard', link: '/doctor/dashboard' },
    { label: 'My Appointments', icon: 'calendar',  link: '/doctor/appointments' },
    { label: 'My Schedule',     icon: 'clock',     link: '/doctor/schedule' },
    { label: 'My Patients',     icon: 'users',     link: '/doctor/patients' },
    { label: 'Medical Records', icon: 'notes',     link: '/doctor/records' }
  ]},
  { title: 'Account', items: [
    { label: 'My Profile',    icon: 'user', link: '/doctor/profile' },
    { label: 'Notifications', icon: 'bell', link: '/doctor/notifications' }
  ]}
];

const ADMIN_NAV: NavGroup[] = [
  { title: 'Overview',   items: [{ label: 'Dashboard', icon: 'dashboard', link: '/admin/dashboard' }] },
  { title: 'Management', items: [
    { label: 'All Patients',     icon: 'users',    link: '/admin/patients' },
    { label: 'All Doctors',      icon: 'doctor',   link: '/admin/doctors' },
    { label: 'All Appointments', icon: 'calendar', link: '/admin/appointments' },
    { label: 'Notifications',    icon: 'bell',     link: '/admin/notifications' }
  ]},
  { title: 'System', items: [
    { label: 'Diagnostics', icon: 'shield', link: '/admin/diagnostics' }
  ]}
];
