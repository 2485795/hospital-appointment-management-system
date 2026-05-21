import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { NotificationApi } from '../../../core/api/notification.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { Notification } from '../../../core/models/models';

@Component({
  selector: 'app-doctor-notifications',
  standalone: true,
  imports: [DatePipe, NgClass, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './notifications.component.html',
  styleUrl:    './notifications.component.css',
})
export class DoctorNotificationsComponent implements OnInit {
  private auth = inject(AuthService);
  private prof = inject(ProfileApi);
  private api  = inject(NotificationApi);

  private get storageKey() { return `read_notifs_doc_${this.auth.userId()}`; }

  private readIds(): Set<number> {
    try { return new Set(JSON.parse(localStorage.getItem(this.storageKey) ?? '[]')); }
    catch { return new Set(); }
  }
  private persistReadId(id: number): void {
    try {
      const ids = this.readIds(); ids.add(id);
      localStorage.setItem(this.storageKey, JSON.stringify([...ids]));
    } catch {}
  }
  private persistAllReadIds(): void {
    try {
      const ids = new Set([...this.readIds(), ...this.data().map(n => n.notificationId)]);
      localStorage.setItem(this.storageKey, JSON.stringify([...ids]));
    } catch {}
  }

  data    = signal<Notification[]>([]);
  tab     = signal<'unread' | 'read'>('unread');
  loading = signal(true);
  marking = signal(false);

  unread = computed(() => this.data().filter(n => n.status === 'UNREAD'));
  read   = computed(() => this.data().filter(n => n.status === 'READ'));
  unreadCount() { return this.unread().length; }

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) { this.loading.set(false); return; }
    this.prof.doctorByUserId(uid).subscribe({
      next: p => this.fetchByIds([p.doctorId, uid]),
      error: () => this.fetchByIds([uid])
    });
  }

  private fetchByIds(ids: number[]): void {
    this.api.byAnyId(ids).subscribe({
      next: rows => {
        const mine = (rows ?? []).filter(n =>
          n.recipientType === 'DOCTOR' || n.recipientType === 'BOTH'
        );
        // Merge backend status with localStorage read IDs so navigation doesn't reset state
        const readSet = this.readIds();
        const merged = mine.map(n =>
          readSet.has(n.notificationId) ? { ...n, status: 'READ' as const } : n
        );
        this.data.set(merged);
        this.loading.set(false);
      },
      error: e => {
        console.error('[doctor/notifications] fetch failed', e);
        this.loading.set(false);
      }
    });
  }

  markRead(n: Notification): void {
    this.persistReadId(n.notificationId);
    this.data.update(arr =>
      arr.map(x => x.notificationId === n.notificationId ? { ...x, status: 'READ' as const } : x)
    );
    this.api.markRead(n.notificationId).subscribe();
  }

  markAll(): void {
    const uid = this.auth.userId();
    if (!uid) return;
    this.marking.set(true);
    this.persistAllReadIds();
    this.data.update(arr => arr.map(n => ({ ...n, status: 'READ' as const })));
    this.prof.doctorByUserId(uid).subscribe({
      next: p => this.api.markAllReadDoctor(p.doctorId).subscribe({
        next: () => this.marking.set(false),
        error: () => this.marking.set(false)
      })
    });
  }

  titleFor(n: Notification) {
    return ({
      APPOINTMENT_BOOKED:    'New appointment booked',
      APPOINTMENT_CANCELLED: 'Appointment cancelled',
      APPOINTMENT_REMINDER:  'Appointment reminder',
      RESCHEDULE_ALERT:      'Appointment rescheduled'
    } as Record<string, string>)[n.type] ?? 'Notification';
  }
  iconName(n: Notification): any {
    if (n.type === 'APPOINTMENT_CANCELLED') return 'x';
    if (n.type === 'APPOINTMENT_REMINDER')  return 'clock';
    return 'check';
  }
  iconBg(n: Notification) {
    if (n.type === 'APPOINTMENT_CANCELLED') return 'bg-rose-50 text-rose-600';
    if (n.type === 'APPOINTMENT_REMINDER')  return 'bg-amber-50 text-amber-600';
    return 'bg-emerald-50 text-emerald-600';
  }
}
