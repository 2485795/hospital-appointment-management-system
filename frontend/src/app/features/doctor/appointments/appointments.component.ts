import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';

import { AuthService } from '../../../core/auth/auth.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { Appointment, MedicalHistory } from '../../../core/models/models';
import { MedicalApi } from '../../../core/api/medical.service';

@Component({
  selector: 'app-doctor-appointments',
  standalone: true,
  imports: [DatePipe, NgClass, TitleCasePipe, FormsModule, RouterLink, TopbarComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './appointments.component.html',
  styleUrl:    './appointments.component.css',
})
export class DoctorAppointmentsComponent implements OnInit {
  private auth    = inject(AuthService);
  private prof    = inject(ProfileApi);
  private api     = inject(AppointmentApi);
  private medApi  = inject(MedicalApi);

  private doctorId = signal<number | null>(null);

  statuses: ('all' | 'scheduled' | 'completed' | 'cancelled')[] = ['all', 'scheduled', 'completed', 'cancelled'];
  status     = signal<'all' | 'scheduled' | 'completed' | 'cancelled'>('all');
  q          = signal('');
  data       = signal<Appointment[]>([]);
  records    = signal<MedicalHistory[]>([]);
  loading    = signal(true);
  completing = signal<number | null>(null);
  completeErr = signal<string | null>(null);

  filtered = computed(() => {
    const list = this.data();
    const s    = this.status();
    const text = this.q().toLowerCase().trim();
    const asc  = (a: Appointment, b: Appointment) => a.appointmentDate.localeCompare(b.appointmentDate);
    const desc = (a: Appointment, b: Appointment) => b.appointmentDate.localeCompare(a.appointmentDate);
    const result = list.filter(a =>
      (s === 'all' || a.status.toLowerCase() === s) &&
      (!text || a.patientName?.toLowerCase().includes(text) || a.department?.toLowerCase().includes(text))
    );
    return s === 'scheduled' ? result.sort(asc) : result.sort(desc);
  });

  hasRecord(a: Appointment): boolean {
    const apptDate = (a.appointmentDate ?? '').slice(0, 10);
    return this.records().some(
      r => r.patientId === a.patientId &&
           (r.dateOfVisit ?? '').slice(0, 10) === apptDate
    );
  }

  markComplete(a: Appointment): void {
    if (this.completing() !== null) return;
    this.completeErr.set(null);
    this.completing.set(a.appointmentId);

    this.api.complete(a.appointmentId).subscribe({
      next: () => {
        // Reload from server so the status change is authoritative
        const did = this.doctorId();
        if (did) {
          this.api.byDoctor(did, 0, 200).subscribe({
            next: page => { this.data.set(page.content); }
          });
        }
        this.completing.set(null);
      },
      error: err => {
        const msg = err?.error?.message
                 || err?.error?.error
                 || err?.message
                 || 'Could not complete appointment.';
        this.completeErr.set(msg);
        this.completing.set(null);
      }
    });
  }

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) return;
    this.prof.doctorByUserId(uid).subscribe({
      next: p => {
        this.doctorId.set(p.doctorId);
        this.api.byDoctor(p.doctorId, 0, 200).subscribe({
          next: page => { this.data.set(page.content); this.loading.set(false); },
          error: () => this.loading.set(false)
        });
        this.medApi.byDoctor(p.doctorId).subscribe({
          next: r => this.records.set(r.data ?? [])
        });
      },
      error: () => this.loading.set(false)
    });
  }
}
