import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { TopbarComponent } from '../../../shared/layout/topbar.component';

import { AppointmentApi } from '../../../core/api/appointment.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { Appointment, DoctorProfile } from '../../../core/models/models';

@Component({
  selector: 'app-admin-appointments',
  standalone: true,
  imports: [DatePipe, NgClass, TitleCasePipe, FormsModule, TopbarComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './appointments.component.html',
  styleUrl:    './appointments.component.css',
})
export class AdminAppointmentsComponent implements OnInit {
  private api  = inject(AppointmentApi);
  private prof = inject(ProfileApi);

  data    = signal<Appointment[]>([]);
  doctors = signal<DoctorProfile[]>([]);

  doctorFilter = signal<number | null>(null);
  status   = signal('');
  q        = signal('');
  dateFrom = signal('');
  dateTo   = signal('');

  filtered = computed(() => {
    const text = this.q().toLowerCase().trim();
    const from = this.dateFrom();
    const to   = this.dateTo();
    return this.data().filter(a => {
      if (this.status() && a.status !== this.status()) return false;
      if (text && !a.patientName?.toLowerCase().includes(text) && !a.department?.toLowerCase().includes(text)) return false;
      if (from && a.appointmentDate < from) return false;
      if (to   && a.appointmentDate > to)   return false;
      return true;
    });
  });

  clearDates(): void { this.dateFrom.set(''); this.dateTo.set(''); }

  ngOnInit(): void {
    this.prof.allDoctors(0, 500).subscribe({
      next: p => { this.doctors.set(p.content); this.reload(); }
    });
  }

  onDoctorChange(id: number | null): void {
    this.doctorFilter.set(id);
    this.reload();
  }

  reload(): void {
    if (this.doctorFilter() == null) {
      // Aggregate per-doctor pages â€” admin view
      const ids = this.doctors().map(d => d.doctorId);
      Promise.all(ids.map(id => this.api.byDoctor(id, 0, 200).toPromise()))
        .then(pages => {
          const merged: Appointment[] = [];
          for (const p of pages) if (p) merged.push(...p.content);
          this.data.set(merged.sort((a, b) => b.appointmentDate.localeCompare(a.appointmentDate)));
        });
    } else {
      this.api.byDoctor(this.doctorFilter()!, 0, 500).subscribe({ next: p => this.data.set(p.content) });
    }
  }
}
