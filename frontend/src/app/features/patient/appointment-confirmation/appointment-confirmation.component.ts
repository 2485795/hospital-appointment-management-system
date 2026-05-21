import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { switchMap } from 'rxjs/operators';
import { of } from 'rxjs';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent }   from '../../../shared/ui/icon.component';
import { AppointmentApi }  from '../../../core/api/appointment.service';
import { ProfileApi }      from '../../../core/api/profile.service';
import { Appointment }     from '../../../core/models/models';

@Component({
  selector: 'app-appointment-confirmation',
  standalone: true,
  imports: [DatePipe, RouterLink, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './appointment-confirmation.component.html',
  styleUrl:    './appointment-confirmation.component.css',
})
export class AppointmentConfirmationComponent implements OnInit {
  private route      = inject(ActivatedRoute);
  private router     = inject(Router);
  private api        = inject(AppointmentApi);
  private profileApi = inject(ProfileApi);

  appt    = signal<(Appointment & { roomNumber?: string }) | null>(null);
  loading = signal(true);
  error   = signal<string | null>(null);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) { this.router.navigateByUrl('/patient/appointments'); return; }

    this.api.getById(id).pipe(
      switchMap(a =>
        this.profileApi.doctorById(a.doctorId).pipe(
          switchMap(doc => {
            const enriched = { ...a, roomNumber: doc.roomNumber ?? undefined };
            return of(enriched);
          })
        )
      )
    ).subscribe({
      next: a => { this.appt.set(a); this.loading.set(false); },
      error: () => {
        this.loading.set(false);
        this.error.set('Could not load appointment details.');
      }
    });
  }

  to12h(time: string): string {
    if (!time) return 'â€”';
    const [h, m] = time.split(':').map(Number);
    const ampm = h >= 12 ? 'PM' : 'AM';
    const hour = h % 12 || 12;
    return `${hour}:${String(m).padStart(2, '0')} ${ampm}`;
  }
}
