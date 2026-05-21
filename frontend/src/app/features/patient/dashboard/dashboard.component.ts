import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass, TitleCasePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { StatCardComponent } from '../../../shared/ui/stat-card.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { AppointmentApi } from '../../../core/api/appointment.service';
import { NotificationApi } from '../../../core/api/notification.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { MedicalApi } from '../../../core/api/medical.service';

import { Appointment, Notification, PatientProfile } from '../../../core/models/models';

@Component({
  selector: 'app-patient-dashboard',
  standalone: true,
  imports: [DatePipe, NgClass, TitleCasePipe, RouterLink, TopbarComponent, StatCardComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './dashboard.component.html',
  styleUrl:    './dashboard.component.css',
})
export class PatientDashboardComponent implements OnInit {
  protected auth = inject(AuthService);
  private appts  = inject(AppointmentApi);
  private notif  = inject(NotificationApi);
  private prof   = inject(ProfileApi);
  private med    = inject(MedicalApi);

  appointments      = signal<Appointment[]>([]);
  notifications     = signal<Notification[]>([]);
  profile           = signal<PatientProfile | null>(null);
  historyCount      = signal(0);
  lastVisit         = signal<string | null>(null);
  loadingAppts      = signal(true);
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

  upcoming  = computed(() => {
    const today = new Date(); today.setHours(0, 0, 0, 0);
    return this.appointments().filter(a =>
      a.status === 'SCHEDULED' && new Date(a.appointmentDate + 'T00:00:00') >= today
    );
  });
  completed = computed(() => this.appointments().filter(a => a.status === 'COMPLETED'));
  unread    = computed(() => this.notifications().filter(n => n.status === 'UNREAD').length);
  nextAppt  = computed(() => this.upcoming()[0]?.appointmentDate ?? null);

  greeting = computed(() => {
    const h = new Date().getHours();
    return h < 12 ? 'morning' : h < 17 ? 'afternoon' : 'evening';
  });
  now = () => new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

  firstName = computed(() => (this.profile()?.name?.split(' ')[0]) ?? (this.auth.email()?.split('@')[0]) ?? 'there');
  initials  = computed(() => {
    const n = this.profile()?.name ?? (this.auth.email() ?? '');
    const parts = n.split(/[\s@.]+/).filter(Boolean);
    return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? '')).toUpperCase() || 'P';
  });

  // â”€â”€ Daily inspiration quotes (one per calendar day â€” same set as doctor portal) â”€â”€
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

  readonly todayQuote: { text: string; author: string } = (() => {
    const d   = new Date();
    const doy = Math.floor(
      (d.getTime() - new Date(d.getFullYear(), 0, 0).getTime()) / 86_400_000
    );
    return this.quotes[doy % this.quotes.length];
  })();

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) return;

    this.appts.byPatient(uid, 0, 10).subscribe({
      next: p => { this.appointments.set(p.content); this.loadingAppts.set(false); },
      error: () => this.loadingAppts.set(false)
    });

    this.notif.unreadByPatient(uid).subscribe({ next: n => this.notifications.set(n), error: () => {} });

    this.prof.patientByUserId(uid).subscribe({
      next: p => {
        this.profile.set(p);
        if (p.name) this.auth.setDisplayName(p.name);
        const incomplete = !p?.name?.trim() || !p?.dateOfBirth || !p?.contactDetails?.trim();
        this.profileIncomplete.set(incomplete);
      },
      error: () => {
        console.info('[patient/dashboard] no profile yet');
        this.profileIncomplete.set(true);
      }
    });

    // MedicalHistory.PatientID is stored as the JWT user id, so we always
    // look up history with the user id â€” independent of profile existence.
    this.med.byPatient(uid).subscribe({
      next: r => {
        const list = r.data ?? [];
        this.historyCount.set(list.length);
        this.lastVisit.set(list[0]?.dateOfVisit ?? null);
      },
      error: e => console.warn('[patient/dashboard] history skipped', e?.status)
    });
  }
}
