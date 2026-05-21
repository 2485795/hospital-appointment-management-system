import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { StatCardComponent } from '../../../shared/ui/stat-card.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { ProfileApi } from '../../../core/api/profile.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { Appointment, DoctorProfile, PatientProfile, Specialisation } from '../../../core/models/models';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [DatePipe, NgClass, RouterLink, TopbarComponent, StatCardComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './dashboard.component.html',
  styleUrl:    './dashboard.component.css',
})
export class AdminDashboardComponent implements OnInit {
  private prof   = inject(ProfileApi);
  private apptApi = inject(AppointmentApi);
  private router = inject(Router);

  patients     = signal<PatientProfile[]>([]);
  doctors      = signal<DoctorProfile[]>([]);
  specs        = signal<Specialisation[]>([]);
  appointments = signal<Appointment[]>([]);

  todayIso = (() => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`; })();

  activeDoctors    = computed(() => this.doctors().filter(d => d.isEmployed).length);
  todayAppts       = computed(() => this.appointments().filter(a => a.appointmentDate === this.todayIso));
  todayCount       = computed(() => this.todayAppts().filter(a => a.status === 'SCHEDULED').length);
  completedToday   = computed(() => this.todayAppts().filter(a => a.status === 'COMPLETED').length);
  cancelledToday   = computed(() => this.todayAppts().filter(a => a.status === 'CANCELLED').length);

  now = () => new Date().toLocaleDateString(undefined, {
    weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'
  });

  initials(name?: string) {
    const p = (name ?? '').split(/\s+/).filter(Boolean);
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || '?';
  }
  specName(id?: number) {
    return this.specs().find(s => s.specialisationId === id)?.name ?? 'â€”';
  }

  ngOnInit(): void {
    forkJoin({
      pat:   this.prof.allPatients(0, 200),
      doc:   this.prof.allDoctors(0, 200),
      spec:  this.prof.allSpecialisations()
    }).subscribe({
      next: ({ pat, doc, spec }) => {
        this.patients.set(pat.content ?? []);
        this.doctors.set(doc.content ?? []);
        this.specs.set(spec ?? []);

        // Aggregate today's appointments across every doctor (admin view).
        const ids = (doc.content ?? []).map(d => d.doctorId);
        if (ids.length) {
          Promise.all(ids.map(id => this.apptApi.byDoctor(id, 0, 100).toPromise()))
            .then(pages => {
              const merged: Appointment[] = [];
              for (const p of pages) if (p) merged.push(...p.content);
              this.appointments.set(merged);
            });
        }
      }
    });
  }

  /** Send the admin straight to the All Doctors page with the create form open. */
  goCreateDoctor(): void {
    this.router.navigate(['/admin/doctors'], { queryParams: { create: '1' } });
  }
}
