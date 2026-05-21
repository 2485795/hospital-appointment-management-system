import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass, TitleCasePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { Appointment } from '../../../core/models/models';

type Tab = 'upcoming' | 'completed' | 'cancelled' | 'all';

@Component({
  selector: 'app-patient-appointments',
  standalone: true,
  imports: [DatePipe, NgClass, TitleCasePipe, RouterLink, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './appointments.component.html',
  styleUrl:    './appointments.component.css',
})
export class PatientAppointmentsComponent implements OnInit {
  private auth    = inject(AuthService);
  private api     = inject(AppointmentApi);
  private profApi = inject(ProfileApi);

  tabs: Tab[] = ['upcoming', 'completed', 'cancelled', 'all'];
  tab               = signal<Tab>('upcoming');
  data              = signal<Appointment[]>([]);
  loading           = signal(true);
  profileIncomplete = signal(false);

  /** Converts "HH:MM" or "HH:MM:SS" (24-hour) to "h:MM AM/PM". */
  to12h(time: string): string {
    if (!time) return 'â€”';
    const [hStr, mStr] = time.split(':');
    let h = parseInt(hStr, 10);
    const m = mStr ?? '00';
    const period = h >= 12 ? 'PM' : 'AM';
    h = h % 12 || 12;
    return `${h}:${m} ${period}`;
  }

  /** Build the exact appointment datetime from date + slotTime ("HH:MM" or "HH:MM:SS"). */
  private apptDateTime(a: Appointment): Date {
    const [hStr, mStr] = (a.slotTime ?? '00:00').split(':');
    const dt = new Date(a.appointmentDate + 'T00:00:00');
    dt.setHours(parseInt(hStr, 10), parseInt(mStr, 10), 0, 0);
    return dt;
  }

  visible = computed(() => {
    const all  = this.data();
    const now  = new Date();
    const asc  = (a: Appointment, b: Appointment) => a.appointmentDate.localeCompare(b.appointmentDate);
    const desc = (a: Appointment, b: Appointment) => b.appointmentDate.localeCompare(a.appointmentDate);
    switch (this.tab()) {
      case 'upcoming':
        // Only show SCHEDULED appointments whose slot time is still in the future
        return all
          .filter(a => a.status === 'SCHEDULED' && this.apptDateTime(a) > now)
          .sort(asc);
      case 'completed':
        // Show COMPLETED appointments AND scheduled ones whose slot time has already passed
        return all
          .filter(a => a.status === 'COMPLETED' ||
            (a.status === 'SCHEDULED' && this.apptDateTime(a) <= now))
          .sort(desc);
      case 'cancelled':
        return all.filter(a => a.status === 'CANCELLED').sort(desc);
      default:
        return [...all].sort(desc);
    }
  });

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) return;

    this.api.byPatient(uid, 0, 100).subscribe({
      next: p => { this.data.set(p.content); this.loading.set(false); },
      error: () => this.loading.set(false)
    });

    this.profApi.patientByUserId(uid).subscribe({
      next: p => {
        const incomplete = !p?.name?.trim() || !p?.dateOfBirth || !p?.contactDetails?.trim();
        this.profileIncomplete.set(incomplete);
      },
      error: () => this.profileIncomplete.set(true) // no profile at all
    });
  }

  canCancel(a: Appointment): boolean {
    if (a.status !== 'SCHEDULED') return false;
    // Build the exact appointment datetime using the slot time (HH:mm or HH:mm:ss)
    const [hStr, mStr] = (a.slotTime ?? '00:00').split(':');
    const apptDateTime = new Date(a.appointmentDate + 'T00:00:00');
    apptDateTime.setHours(parseInt(hStr, 10), parseInt(mStr, 10), 0, 0);
    // Only allow cancellation if the appointment is strictly in the future
    return apptDateTime > new Date();
  }

  doctorInitials(name: string): string {
    const p = (name ?? '').split(/\s+/).filter(Boolean);
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || 'D';
  }

  cancel(a: Appointment): void {
    if (!confirm(`Cancel appointment with Dr. ${a.doctorName}?`)) return;
    this.api.cancel(a.appointmentId).subscribe({
      next: updated => this.data.update(arr => arr.map(x => x.appointmentId === updated.appointmentId ? updated : x))
    });
  }
}
