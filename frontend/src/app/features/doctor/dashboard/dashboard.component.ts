import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass, TitleCasePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { StatCardComponent } from '../../../shared/ui/stat-card.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { SlotApi } from '../../../core/api/slot.service';
import { Appointment, DoctorProfile, MedicalHistory, Slot, Specialisation } from '../../../core/models/models';
import { MedicalApi } from '../../../core/api/medical.service';

@Component({
  selector: 'app-doctor-dashboard',
  standalone: true,
  imports: [DatePipe, NgClass, TitleCasePipe, RouterLink, TopbarComponent, StatCardComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './dashboard.component.html',
  styleUrl:    './dashboard.component.css',
})
export class DoctorDashboardComponent implements OnInit {
  protected auth   = inject(AuthService);
  private apptApi  = inject(AppointmentApi);
  private profApi  = inject(ProfileApi);
  private slotApi  = inject(SlotApi);
  private medApi   = inject(MedicalApi);

  profile      = signal<DoctorProfile | null>(null);
  appts        = signal<Appointment[]>([]);
  slots        = signal<Slot[]>([]);
  records      = signal<MedicalHistory[]>([]);
  loadingAppts = signal(true);
  needsProfile = signal(false);
  completing   = signal<number | null>(null);
  completeErr  = signal<string | null>(null);

  todayIso() { return new Date().toISOString().slice(0, 10); }
  today()    { return new Date(); }

  todays      = computed(() => this.appts().filter(a => a.appointmentDate === this.todayIso()));
  todaysSlots = computed(() =>
    this.slots()
      .filter(s => s.slotDate === this.todayIso())
      .sort((a, b) => a.startTime.localeCompare(b.startTime))
  );
  completedToday = computed(() => this.todays().filter(a => a.status === 'COMPLETED').length);
  /** Today's booked appointments that are not yet completed (excludes cancelled). */
  pendingToday   = computed(() =>
    this.todays().filter(a => a.status === 'SCHEDULED').length
  );
  allCompleted   = computed(() => this.appts().filter(a => a.status === 'COMPLETED').length);
  patientsCount  = computed(() => new Set(this.appts().map(a => a.patientId)).size);

  greeting = computed(() => {
    const h = new Date().getHours();
    return h < 12 ? 'morning' : h < 17 ? 'afternoon' : 'evening';
  });
  now      = () => new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  lastName = computed(() =>
    (this.profile()?.name?.split(' ').slice(-1)[0]) ??
    (this.auth.email()?.split('@')[0]) ?? 'Doctor'
  );
  initials = computed(() => {
    const n = this.profile()?.name ?? this.auth.email() ?? '';
    const p = n.split(/[\s@.]+/).filter(Boolean);
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || 'D';
  });
  /** Real specialisation name fetched from the lookup table (e.g. "Cardiology"). */
  specialisationName = signal<string>('');

  specialty = computed(() =>
    this.specialisationName() || this.profile()?.qualificationLevel || ''
  );

  /** First name only â€” shown in the greeting title. */
  firstName = computed(() =>
    this.profile()?.name?.split(' ')[0] ??
    this.auth.email()?.split('@')[0]?.split(/[._\-+]/)[0] ?? 'Doctor'
  );

  // â”€â”€ Daily inspiration quotes (one shown per calendar day) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
  readonly quotes: { text: string; author: string }[] = [
    { text: "Take care of your body. It's the only place you have to live.", author: "Jim Rohn" },
    { text: "The greatest wealth is health.", author: "Virgil" },
    { text: "It is health that is real wealth, not pieces of gold and silver.", author: "Mahatma Gandhi" },
    { text: "To keep the body in good health is a duty â€” otherwise we shall not be able to keep our mind strong and clear.", author: "Buddha" },
    { text: "The first wealth is health.", author: "Ralph Waldo Emerson" },
    { text: "A healthy outside starts from the inside.", author: "Robert Urich" },
    { text: "Health is not about the weight you lose, but about the life you gain.", author: "Unknown" },
    { text: "The mind and body are not separate. What affects one, affects the other.", author: "Unknown" },
    { text: "Sleep is the best meditation.", author: "Dalai Lama" },
    { text: "Happiness is the highest form of health.", author: "Dalai Lama" },
    { text: "Those who think they have no time for exercise will sooner or later have to find time for illness.", author: "Edward Stanley" },
    { text: "True silence is the rest of the mind, and is to the spirit what sleep is to the body.", author: "William Penn" },
    { text: "A good laugh and a long sleep are the best cures in the doctor's book.", author: "Irish Proverb" },
    { text: "He who has health has hope, and he who has hope has everything.", author: "Arabian Proverb" },
    { text: "Health is a state of complete harmony of the body, mind, and spirit.", author: "B.K.S. Iyengar" },
    { text: "In every walk with nature, one receives far more than he seeks.", author: "John Muir" },
    { text: "Your body hears everything your mind says.", author: "Naomi Judd" },
    { text: "Physical fitness is not only one of the most important keys to a healthy body, it is the basis of dynamic and creative intellectual activity.", author: "John F. Kennedy" },
    { text: "Life is not merely to be alive, but to be well.", author: "Marcus Martial" },
    { text: "The groundwork of all happiness is health.", author: "Leigh Hunt" },
    { text: "Laughter is the best medicine.", author: "Proverb" },
    { text: "The secret of health for both mind and body is not to mourn the past, nor to worry about the future, but to live the present moment wisely.", author: "Buddha" },
    { text: "Health is like money â€” we never have a true idea of its value until we lose it.", author: "Josh Billings" },
    { text: "Keeping your body healthy is an expression of gratitude to the whole cosmos.", author: "Thich Nhat Hanh" },
    { text: "Every day is a second chance.", author: "Unknown" },
    { text: "Rest when you're weary. Refresh and renew yourself, your body, your mind, your spirit.", author: "Ralph Marston" },
    { text: "Health is the soul that animates all the enjoyments of life, which fade and are tasteless without it.", author: "Seneca" },
    { text: "Wellness is the complete integration of body, mind, and spirit.", author: "Greg Anderson" },
    { text: "The body is a sacred garment.", author: "Martha Graham" },
    { text: "Small steps in the right direction can turn out to be the biggest step of your life.", author: "Unknown" },
    { text: "An early morning walk is a blessing for the whole day.", author: "Henry David Thoreau" },
    { text: "You don't have to be great to start, but you have to start to be great.", author: "Zig Ziglar" },
    { text: "The doctor of the future will give no medicine, but will instruct his patients in care of the human frame.", author: "Thomas Edison" },
    { text: "Every human being is the author of his own health or disease.", author: "Buddha" },
    { text: "To enjoy the glow of good health, you must exercise.", author: "Gene Tunney" },
    { text: "Nurture your mind with great thoughts, for you will never go higher than you think.", author: "Benjamin Disraeli" },
    { text: "Take care of your inner self â€” your body will follow.", author: "Unknown" },
    { text: "It's not about having time. It's about making time.", author: "Unknown" },
    { text: "A calm mind brings inner strength and self-confidence â€” that's very important for good health.", author: "Dalai Lama" },
    { text: "The secret of getting ahead is getting started.", author: "Mark Twain" },
  ];

  /** Index locked to today's calendar date â€” changes automatically at midnight. */
  readonly todayQuote: { text: string; author: string } = (() => {
    const d   = new Date();
    const doy = Math.floor(
      (d.getTime() - new Date(d.getFullYear(), 0, 0).getTime()) / 86_400_000
    );
    return this.quotes[doy % this.quotes.length];
  })();

  /** True when a medical record exists for this patient on this appointment's date. */
  hasRecord(a: Appointment): boolean {
    const apptDate = (a.appointmentDate ?? '').slice(0, 10);
    return this.records().some(
      r => r.patientId === a.patientId &&
           (r.dateOfVisit ?? '').slice(0, 10) === apptDate
    );
  }

  initialsOf(name: string): string {
    const p = name?.split(/\s+/).filter(Boolean) ?? [];
    return ((p[0]?.[0] ?? '') + (p[1]?.[0] ?? '')).toUpperCase() || '?';
  }

  /** Converts 24-hour "HH:mm" to "h:mm AM/PM". e.g. "14:30" â†’ "2:30 PM" */
  to12h(time: string): string {
    if (!time) return time;
    const [hStr, mStr] = time.split(':');
    const h = Number(hStr);
    const m = Number(mStr ?? 0);
    const period = h >= 12 ? 'PM' : 'AM';
    const hour   = h % 12 || 12;
    return `${hour}:${String(m).padStart(2, '0')} ${period}`;
  }

  markComplete(a: Appointment): void {
    if (this.completing() !== null) return;
    this.completeErr.set(null);
    this.completing.set(a.appointmentId);

    this.apptApi.complete(a.appointmentId).subscribe({
      next: () => {
        // Reload appointments from server so UI always reflects true state
        this.apptApi.byDoctor(this.profile()!.doctorId, 0, 100).subscribe({
          next: page => { this.appts.set(page.content); }
        });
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

    this.profApi.doctorByUserId(uid).subscribe({
      next: p => {
        this.profile.set(p);
        if (p.name) this.auth.setDisplayName(p.name);

        // Load appointments
        this.apptApi.byDoctor(p.doctorId, 0, 100).subscribe({
          next: page => { this.appts.set(page.content); this.loadingAppts.set(false); },
          error: () => this.loadingAppts.set(false)
        });

        // Load today's slots
        this.slotApi.byDoctorAndDate(p.doctorId, this.todayIso())
          .subscribe({ next: s => this.slots.set(s) });

        // Resolve specialisation name from the lookup table
        if (p.specialisationId) {
          this.profApi.allSpecialisations().subscribe({
            next: (specs: Specialisation[]) => {
              const match = specs.find(s => s.specialisationId === p.specialisationId);
              if (match) this.specialisationName.set(match.name);
            }
          });
        }

        // Load medical records so hasRecord() can check if a record exists
        this.medApi.byDoctor(p.doctorId).subscribe({
          next: r => this.records.set(r.data ?? [])
        });

      },
      error: () => {
        this.loadingAppts.set(false);
        this.needsProfile.set(true);
      }
    });
  }
}
