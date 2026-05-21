import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { NotificationApi } from '../../../core/api/notification.service';
import { Notification } from '../../../core/models/models';

@Component({
  selector: 'app-admin-notifications',
  standalone: true,
  imports: [DatePipe, NgClass, FormsModule, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './notifications.component.html',
  styleUrl:    './notifications.component.css',
})
export class AdminNotificationsComponent implements OnInit {
  private api = inject(NotificationApi);

  data    = signal<Notification[]>([]);
  loading = signal(true);
  filterType   = signal('');
  filterStatus = signal('');
  q = signal('');

  filtered = computed(() => {
    const text = this.q().toLowerCase().trim();
    return this.data().filter(n =>
      (!this.filterType()   || n.recipientType === this.filterType()) &&
      (!this.filterStatus() || n.status        === this.filterStatus()) &&
      (!text                || n.message?.toLowerCase().includes(text))
    );
  });

  unread = computed(() => this.filtered().filter(n => n.status === 'UNREAD'));
  read   = computed(() => this.filtered().filter(n => n.status === 'READ'));

  ngOnInit(): void {
    this.api.all(0, 500).subscribe({
      next: p => { this.data.set(p.content ?? []); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  delete(n: Notification): void {
    if (!confirm(`Delete this notification?\n"${n.message}"`)) return;
    this.api.delete(n.notificationId).subscribe({
      next: () => this.data.update(arr => arr.filter(x => x.notificationId !== n.notificationId))
    });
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
