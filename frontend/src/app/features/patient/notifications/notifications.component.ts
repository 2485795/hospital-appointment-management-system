import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { NotificationApi } from '../../../core/api/notification.service';
import { Notification } from '../../../core/models/models';

@Component({
  selector: 'app-patient-notifications',
  standalone: true,
  imports: [DatePipe, NgClass, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './notifications.component.html',
  styleUrl:    './notifications.component.css',
})
export class PatientNotificationsComponent implements OnInit {
  private auth = inject(AuthService);
  private api  = inject(NotificationApi);

  private get storageKey() { return `read_notifs_${this.auth.userId()}`; }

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

  data   = signal<Notification[]>([]);
  tab    = signal<'unread' | 'read'>('unread');
  unread = computed(() => this.data().filter(n => n.status === 'UNREAD'));
  read   = computed(() => this.data().filter(n => n.status === 'READ'));
  unreadCount() { return this.unread().length; }

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) return;
    this.api.byPatient(uid, 0, 100).subscribe({
      next: p => {
        const readSet = this.readIds();
        const merged = (p.content ?? []).map(n =>
          readSet.has(n.notificationId) ? { ...n, status: 'READ' as const } : n
        );
        this.data.set(merged);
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
    this.persistAllReadIds();
    this.data.update(arr => arr.map(n => ({ ...n, status: 'READ' as const })));
    this.api.markAllReadPatient(uid).subscribe();
  }

  titleFor(n: Notification) {
    return ({
      APPOINTMENT_BOOKED:    'Appointment confirmed',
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
